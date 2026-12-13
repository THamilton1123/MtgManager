package com.magMan.controller;


import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.magMan.auth.*;
import com.magMan.entity.User;
import com.magMan.persistence.GenericDao;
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
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@WebServlet(
        urlPatterns = {"/auth"}
)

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
        String userEmail = null;
        User currentUser = null;

        if (authCode == null) {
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
                    userEmail = jwt.getClaim("email").asString();

                    currentUser = syncUserWithDatabase(cardOwnerId, userName, userEmail);

                    req.getSession().setAttribute("user", currentUser);
                    req.getSession().setAttribute("userName", userName);
                    req.getSession().setAttribute("cardOwnerId", cardOwnerId);
                } else {
                    return;
                }
            } catch (IOException e) {
                logger.error("Error getting or validating the token: {}", e.getMessage(), e);
                resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Call to Cognito failed, or the token payload was corrupted");
                return;
            } catch (InterruptedException e) {
                logger.error("Error getting token from Cognito oauth url {}", e.getMessage(), e);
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

        logger.debug("Response headers: {}", response.headers().toString());
        logger.debug("Response body: {}", response.body().toString());

        ObjectMapper mapper = new ObjectMapper();
        TokenResponse tokenResponse = mapper.readValue(response.body().toString(), TokenResponse.class);
        logger.debug("Id token: {}", tokenResponse.getIdToken());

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

        String keyId = tokenHeader.getKid();
        String alg = tokenHeader.getAlg();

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

        BigInteger modulus = new BigInteger(1, org.apache.commons.codec.binary.Base64.decodeBase64(properKey.getN()));
        BigInteger exponent = new BigInteger(1, org.apache.commons.codec.binary.Base64.decodeBase64(properKey.getE()));

        PublicKey publicKey = null;
        try {
            publicKey = KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(modulus, exponent));
        } catch (InvalidKeySpecException e) {
            logger.error("Invalid Key Error {}", e.getMessage(), e);
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Cryptographic key structure mismatch: the key data is invalid or corrupted.");
            return null;
        } catch (NoSuchAlgorithmException e) {
            logger.error("Algorithm Error {}", e.getMessage(), e);
            resp.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "System environment error: 'RSA' cryptographic algorithm is unavailable.");
            return null;
        }

        Algorithm algorithm = Algorithm.RSA256((RSAPublicKey) publicKey, null);

        String iss = String.format("https://cognito-idp.%s.amazonaws.com/%s", region, poolId);

        JWTVerifier verifier = JWT.require(algorithm)
                .withIssuer(iss)
                .withClaim("token_use", "id")
                .build();

        DecodedJWT jwt = verifier.verify(tokenResponse.getIdToken());
        String userName = jwt.getClaim("cognito:username").asString();
        logger.debug("here's the user's username: {}", userName);

        logger.debug("here are all the available claims: {}", jwt.getClaims());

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
            logger.debug("Keys are loaded. Here's e: {}", jwks.getKeys().get(0).getE());
        } catch (IOException ioException) {
            logger.error("Cannot load json: {}", ioException.getMessage(), ioException);
        } catch (Exception e) {
            logger.error("Error loading json: {}", e.getMessage(), e);
        }
    }

    /**
     * Looks up the authenticated Cognito user in the local database by {@code cognitoSub},
     * links a seeded placeholder user row if both {@code userName} and {@code email} match,
     * or inserts a new {@link User} record on first login.
     *
     * @param cognitoSub the unique AWS Cognito subject UUID ({@code sub})
     * @param userName   the AWS Cognito username ({@code cognito:username})
     * @param email      the user's verified email address
     * @return the persisted {@link User} entity
     */
    private User syncUserWithDatabase(String cognitoSub, String userName, String email) {
        GenericDao<User> userDao = new GenericDao<>(User.class);

        List<User> usersBySub = userDao.getByPropertyEqual("cognitoSub", cognitoSub);
        if (!usersBySub.isEmpty()) {
            User existingUser = usersBySub.get(0);
            if (email != null && !email.equals(existingUser.getEmail())) {
                existingUser.setEmail(email);
                userDao.update(existingUser);
            }
            return existingUser;
        }

        if (userName != null && email != null) {
            List<User> matchingSeedUsers = userDao.getByPropertiesEqual(
                    Map.of(
                            "userName", userName,
                            "email", email
                    )
            );
            if (!matchingSeedUsers.isEmpty()) {
                User seedUser = matchingSeedUsers.get(0);
                if (seedUser.getCognitoSub() != null && seedUser.getCognitoSub().startsWith("test-")) {
                    seedUser.setCognitoSub(cognitoSub);
                    userDao.update(seedUser);
                    return seedUser;
                }
            }
        }

        // 3. First-time Cognito user: insert new User record
        User newUser = new User(cognitoSub, userName, email);
        int newId = userDao.insert(newUser);
        newUser.setId(newId);
        return newUser;
    }
}

