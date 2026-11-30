package com.magMan.controller;


import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.magMan.auth.*;
import com.magMan.util.PropertiesLoader;
import org.apache.commons.io.FileUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;
import java.math.BigInteger;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.RSAPublicKeySpec;
import java.util.Base64;
import java.util.HashMap;
import java.util.stream.Collectors;


@WebServlet(
        urlPatterns = {"/auth"}
)
// TO DO if something goes wrong it this process, route to an error page. Currently, errors are only caught and logged.
/**
 * Inspired by: https://stackoverflow.com/questions/52144721/how-to-get-access-token-using-client-credentials-using-java-code
 */

public class Auth extends HttpServlet implements PropertiesLoader {
    private String clientId;
    private String clientSecret;
    private String oAuthUrl;
    private String loginUrl;
    private String redirectUrl;
    private String region;
    private String poolId;
    Keys jwks;

    private final Logger logger = LogManager.getLogger(this.getClass());

    @Override
    public void init() throws ServletException {
        super.init();
        ServletContext context = getServletContext();
        this.clientId = (String) context.getAttribute("cognito.client.id");
        this.clientSecret = (String) context.getAttribute("cognito.client.secret");
        this.oAuthUrl = (String) context.getAttribute("cognito.oauthURL");
        this.loginUrl = (String) context.getAttribute("cognito.loginURL");
        this.region = (String) context.getAttribute("cognito.region");
        this.poolId = (String) context.getAttribute("cognito.poolId");

        // Someday, maybe I'll be able to make this webapp httpS capable.
        // On that day, I can use that url as the COGNITO_REDIRECT_URL.
        // This way, I won't need my own local tomcat server running in order to
        // use this webapp, I'll be able to just navigate to the webapp on any
        // device, at any time, and it'll work.  At least, that's my understanding
        // right now (11/1/26).  So, I'm keeping the 'if' check below, even though
        // there currently is no COGNITO_REDIRECT_URL property in my
        // ElasticBeanstalk environment.
        String redirectUrl = System.getenv("COGNITO_REDIRECT_URL");
        if (redirectUrl == null || redirectUrl.trim().isEmpty()) {
            redirectUrl = (String) context.getAttribute("cognito.redirectURL");
        }
        this.redirectUrl = redirectUrl;

        loadKey();
    }

    /**
     * Gets the auth code from the request and exchanges it for a token containing user info.
     * @param req servlet request
     * @param resp servlet response
     * @throws ServletException
     * @throws IOException
     */
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String authCode = req.getParameter("code");
        String userName = null;
        String cardOwnerId = null;

        if (authCode == null) {
            //TO DO forward to an error page or back to the login
            logger.error("Missing authCode in Cognito callback");
            resp.sendRedirect(loginUrl);
            return;
        } else {
            HttpRequest authRequest = buildAuthRequest(authCode);
            try {
                TokenResponse tokenResponse = getToken(authRequest);
                DecodedJWT jwt = validate(tokenResponse, resp);
                if (jwt != null) {
                    userName = jwt.getClaim("cognito:username").asString();
                    cardOwnerId = jwt.getSubject();
                    req.getSession().setAttribute("userName", userName);
                    req.getSession().setAttribute("cardOwnerId", cardOwnerId);
                } else {
                    return;
                }
            } catch (IOException e) {
                logger.error("Error getting or validating the token: " + e.getMessage(), e);
                //TO DO forward to an error page
                resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Call to Cognito failed, or the token payload was corrupted");
                return;
            } catch (InterruptedException e) {
                logger.error("Error getting token from Cognito oauth url " + e.getMessage(), e);
                //TO DO forward to an error page
                resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "The runtime thread handling the HTTP client request was cut short.");
                return;
            }
        }
        RequestDispatcher dispatcher = req.getRequestDispatcher("index.jsp");
        dispatcher.forward(req, resp);

    }

    /**
     * Sends the request for a token to Cognito and maps the response
     * @param authRequest the request to the oauth2/token url in cognito
     * @return response from the oauth2/token endpoint which should include id token, access token and refresh token
     * @throws IOException
     * @throws InterruptedException
     */
    private TokenResponse getToken(HttpRequest authRequest) throws IOException, InterruptedException {
        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<?> response = null;

        response = client.send(authRequest, HttpResponse.BodyHandlers.ofString());

        // Uncomment the below loggers for debugging only.
        // They log very sensitive information.
        //logger.debug("Response headers: " + response.headers().toString());
        //logger.debug("Response body: " + response.body().toString());

        ObjectMapper mapper = new ObjectMapper();
        TokenResponse tokenResponse = mapper.readValue(response.body().toString(), TokenResponse.class);
        //logger.debug("Id token: " + tokenResponse.getIdToken());

        return tokenResponse;

    }

    /**
     * Get values out of the header to verify the token is legit. If it is legit, get the claims from it, such
     * as username.
     * @param tokenResponse
     * @return
     * @throws IOException
     */
    private DecodedJWT validate(TokenResponse tokenResponse, HttpServletResponse resp) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        CognitoTokenHeader tokenHeader = mapper.readValue(CognitoJWTParser.getHeader(tokenResponse.getIdToken()).toString(), CognitoTokenHeader.class);

        // Header should have kid and alg- https://docs.aws.amazon.com/cognito/latest/developerguide/amazon-cognito-user-pools-using-the-id-token.html
        String keyId = tokenHeader.getKid();
        String alg = tokenHeader.getAlg();

        // to do pick proper key from the two - it just so happens that the first one works for my case
        KeysItem properKey = null;

        for (KeysItem key : jwks.getKeys()) {
            if (key.getKid().equals(keyId)) {
                properKey = key;
                break;
            }
        }

        if (properKey == null) {
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Token validation failed: Unknown key identifier (kid).");
            return null;
        }

        // Use Key's N and E
        BigInteger modulus = new BigInteger(1, org.apache.commons.codec.binary.Base64.decodeBase64(properKey.getN()));
        BigInteger exponent = new BigInteger(1, org.apache.commons.codec.binary.Base64.decodeBase64(properKey.getE()));

        // TO DO the following is "happy path", what if the exceptions are caught?
        // Create a public key
        PublicKey publicKey = null;
        try {
            publicKey = KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(modulus, exponent));
        } catch (InvalidKeySpecException e) {
            logger.error("Invalid Key Error " + e.getMessage(), e);
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Cryptographic key structure mismatch: the key data is invalid or corrupted.");
            return null;
        } catch (NoSuchAlgorithmException e) {
            logger.error("Algorithm Error " + e.getMessage(), e);
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "System environment error: 'RSA' cryptographic algorithm is unavailable.");
            return null;
        }

        // get an algorithm instance
        Algorithm algorithm = Algorithm.RSA256((RSAPublicKey) publicKey, null);

        // Verify ISS field of the token to make sure it's from the Cognito source
        String iss = String.format("https://cognito-idp.%s.amazonaws.com/%s", region, poolId);

        JWTVerifier verifier = JWT.require(algorithm)
                .withIssuer(iss)
                .withClaim("token_use", "id") // make sure you're verifying id token
                .build();

        // Verify the token
        DecodedJWT jwt = verifier.verify(tokenResponse.getIdToken());
        String userName = jwt.getClaim("cognito:username").asString();
        logger.debug("here's the user's username: {}", userName);

        // Un-comment the below logger for debugging, otherwise, leave it.
        // It logs sensitive information (all claims).
        //logger.debug("here are all the available claims: {}", jwt.getClaims());

        // TO DO decide what you want to do with the info!
        // for now, I'm just returning username for display back to the browser

        return jwt;
    }

    /** Create the auth url and use it to build the request.
     *
     * @param authCode auth code received from Cognito as part of the login process
     * @return the constructed oauth request
     */
    private HttpRequest buildAuthRequest(String authCode) {
        String keys = clientId + ":" + clientSecret;

        HashMap<String, String> parameters = new HashMap<>();
        parameters.put("grant_type", "authorization_code");
        parameters.put("client-secret", clientSecret);
        parameters.put("client_id", clientId);
        parameters.put("code", authCode);
        parameters.put("redirect_uri", redirectUrl);

        String form = parameters.keySet().stream()
                .map(key -> key + "=" + URLEncoder.encode(parameters.get(key), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));

        String encoding = Base64.getEncoder().encodeToString(keys.getBytes());

        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(oAuthUrl))
                .headers("Content-Type", "application/x-www-form-urlencoded", "Authorization", "Basic " + encoding)
                .POST(HttpRequest.BodyPublishers.ofString(form)).build();
        return request;
    }

    /**
     * Gets the JSON Web Key Set (JWKS) for the user pool from cognito and loads it
     * into objects for easier use.
     *
     * JSON Web Key Set (JWKS) location: https://cognito-idp.{region}.amazonaws.com/{userPoolId}/.well-known/jwks.json
     * Demo url: https://cognito-idp.us-east-2.amazonaws.com/us-east-2_XaRYHsmKB/.well-known/jwks.json
     *
     * @see Keys
     * @see KeysItem
     */
    private void loadKey() {
        ObjectMapper mapper = new ObjectMapper();

        try {
            URL jwksURL = new URL(String.format("https://cognito-idp.%s.amazonaws.com/%s/.well-known/jwks.json", region, poolId));
            File jwksFile = new File("jwks.json");
            FileUtils.copyURLToFile(jwksURL, jwksFile);
            jwks = mapper.readValue(jwksFile, Keys.class);
            logger.debug("Keys are loaded. Here's e: " + jwks.getKeys().get(0).getE());
        } catch (IOException ioException) {
            logger.error("Cannot load json..." + ioException.getMessage(), ioException);
        } catch (Exception e) {
            logger.error("Error loading json" + e.getMessage(), e);
        }
    }
}

