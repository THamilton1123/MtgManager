package com.magMan.scryfall;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;

/**
 * The type Scryfall search criteria.
 */
public class SearchCriteria {
    private String name;
    private boolean exactName = false;
    private List<SearchFilterTerm> setCodeTerms = new ArrayList<>();
    private List<SearchFilterTerm> rarityTerms = new ArrayList<>();
    private String oracleText;
    private List<SearchFilterTerm> superTypeTerms = new ArrayList<>();
    private List<SearchFilterTerm> cardTypeTerms = new ArrayList<>();
    private List<SearchFilterTerm> subTypeTerms = new ArrayList<>();
    private List<SearchFilterTerm> legalityTerms = new ArrayList<>();
    private String manaCost;
    private Integer cmc;
    private boolean noManaCost = false;
    private List<String> colors = new ArrayList<>();
    private String colorSearchType;
    private List<String> colorIdentity = new ArrayList<>();
    private String colorIdentitySearchType;
    private String power;
    private String toughness;
    private String loyalty;
    private String flavorText;
    private String artistName;
    private String language;
    private String cmcOperator;
    private String powerOperator;
    private String toughnessOperator;
    private String loyaltyOperator;
    private String uniqueMode = "cards";
    private boolean includeExtras = false;
    private boolean includeVariations = false;
    private boolean includeMultilingual = false;

    public SearchCriteria() {}

    /**
     * Parses search form parameters from an incoming {@link HttpServletRequest} into a populated
     * {@link SearchCriteria} instance. Extracts card name and exact-match settings, Oracle rules
     * text, multi-term {@code IS}/{@code NOT} and {@code AND}/{@code OR} filter groups (sets,
     * rarities, supertypes, card types, subtypes, and format legalities), unique deduplication
     * mode, and global inclusion toggles (extras, variations, and multilingual printings).
     *
     * @param req the incoming {@link HttpServletRequest} submitted from the card search form
     * @return a populated {@link SearchCriteria} object reflecting the active request parameters
     */
    public static SearchCriteria buildCriteriaFromRequest(HttpServletRequest req) {
        SearchCriteria criteria = new SearchCriteria();

        String searchName = req.getParameter("searchName");
        if (searchName != null && !searchName.trim().isEmpty()) {
            criteria.setName(searchName);
        }
        criteria.setExactName("true".equals(req.getParameter("exactName")));

        criteria.setSetCodeTerms(parseFilterTerms(req, "setCode", "setCodeNegated", "setCodeJoin"));
        criteria.setRarityTerms(parseFilterTerms(req, "rarity", "rarityNegated", "rarityJoin"));

        String oracleText = req.getParameter("oracleText");
        if (oracleText != null && !oracleText.trim().isEmpty()) {
            criteria.setOracleText(oracleText.trim());
        }

        criteria.setSuperTypeTerms(parseFilterTerms(req, "superType", "superTypeNegated", "superTypeJoin"));
        criteria.setCardTypeTerms(parseFilterTerms(req, "cardType", "cardTypeNegated", "cardTypeJoin"));
        criteria.setSubTypeTerms(parseFilterTerms(req, "subType", "subTypeNegated", "subTypeJoin"));

        criteria.setLegalityTerms(parseFilterTerms(req, "legalityTerm", "legalityTermNegated", "legalityTermJoin"));

        String uniqueMode = req.getParameter("uniqueMode");
        if (uniqueMode != null && !uniqueMode.trim().isEmpty()) {
            criteria.setUniqueMode(uniqueMode.trim());
        }

        criteria.setIncludeExtras("true".equals(req.getParameter("includeExtras")));
        criteria.setIncludeVariations("true".equals(req.getParameter("includeVariations")));
        criteria.setIncludeMultilingual("true".equals(req.getParameter("includeMultilingual")));

        return criteria;
    }

    /**
     * Parses parallel multi-value request parameter arrays into an ordered list of
     * {@link SearchFilterTerm} objects representing {@code IS}/{@code NOT} negation and
     * {@code AND}/{@code OR} join semantics. Blank values are skipped, and the first term's
     * join operator always defaults to {@code AND} ({@code joinWithOr = false}).
     *
     * @param req          the incoming {@link HttpServletRequest} containing the filter parameter arrays
     * @param valueParam   the request parameter name holding the filter values
     * @param negatedParam the request parameter name holding parallel {@code "true"}/{@code "false"} negation flags
     * @param joinParam    the request parameter name holding parallel {@code "AND"}/{@code "OR"} join operators
     * @return a {@link List} of populated {@link SearchFilterTerm} instances, or an empty list if no values are present
     */
    private static List<SearchFilterTerm> parseFilterTerms(HttpServletRequest req,
                                                           String valueParam,
                                                           String negatedParam,
                                                           String joinParam) {
        List<SearchFilterTerm> result = new ArrayList<>();
        String[] values = req.getParameterValues(valueParam);
        if (values == null || values.length == 0) {
            return result;
        }

        String[] negatedFlags = req.getParameterValues(negatedParam);
        String[] joinFlags = req.getParameterValues(joinParam);

        for (int i = 0; i < values.length; i++) {
            String rawVal = values[i];
            if (rawVal == null || rawVal.trim().isEmpty()) {
                continue;
            }
            boolean isNegated = (negatedFlags != null && i < negatedFlags.length)
                    && "true".equalsIgnoreCase(negatedFlags[i]);
            boolean isOr = (i > 0 && joinFlags != null && i < joinFlags.length)
                    && "OR".equalsIgnoreCase(joinFlags[i]);

            result.add(new SearchFilterTerm(rawVal.trim(), isNegated, isOr));
        }
        return result;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public boolean isExactName() {
        return exactName;
    }

    public void setExactName(boolean exactName) {
        this.exactName = exactName;
    }

    public List<SearchFilterTerm> getSetCodeTerms() { return setCodeTerms; }

    public void setSetCodeTerms(List<SearchFilterTerm> setCodeTerms) { this.setCodeTerms = setCodeTerms; }

    public List<SearchFilterTerm> getRarityTerms() { return rarityTerms; }

    public void setRarityTerms(List<SearchFilterTerm> rarityTerms) { this.rarityTerms = rarityTerms; }

    public String getOracleText() {
        return oracleText;
    }

    public void setOracleText(String oracleText) {
        this.oracleText = oracleText;
    }

    public List<SearchFilterTerm> getSuperTypeTerms() { return superTypeTerms; }

    public void setSuperTypeTerms(List<SearchFilterTerm> superTypeTerms) { this.superTypeTerms = superTypeTerms; }

    public List<SearchFilterTerm> getCardTypeTerms() { return cardTypeTerms; }

    public void setCardTypeTerms(List<SearchFilterTerm> cardTypeTerms) { this.cardTypeTerms = cardTypeTerms; }

    public List<SearchFilterTerm> getSubTypeTerms() { return subTypeTerms; }

    public void setSubTypeTerms(List<SearchFilterTerm> subTypeTerms) { this.subTypeTerms = subTypeTerms; }

    public List<SearchFilterTerm> getLegalityTerms() { return legalityTerms; }

    public void setLegalityTerms(List<SearchFilterTerm> legalityTerms) { this.legalityTerms = legalityTerms; }

    public String getManaCost() {
        return manaCost;
    }

    public void setManaCost(String manaCost) {
        this.manaCost = manaCost;
    }

    public Integer getCmc() {
        return cmc;
    }

    public void setCmc(Integer cmc) {
        this.cmc = cmc;
    }

    public boolean isNoManaCost() {
        return noManaCost;
    }

    public void setNoManaCost(boolean noManaCost) {
        this.noManaCost = noManaCost;
    }

    public List<String> getColors() {
        return colors;
    }

    public void setColors(List<String> colors) {
        this.colors = colors;
    }

    public String getColorSearchType() {
        return colorSearchType;
    }

    public void setColorSearchType(String colorSearchType) {
        this.colorSearchType = colorSearchType;
    }

    public List<String> getColorIdentity() {
        return colorIdentity;
    }

    public void setColorIdentity(List<String> colorIdentity) {
        this.colorIdentity = colorIdentity;
    }

    public String getColorIdentitySearchType() {
        return colorIdentitySearchType;
    }

    public void setColorIdentitySearchType(String colorIdentitySearchType) {
        this.colorIdentitySearchType = colorIdentitySearchType;
    }

    public String getPower() {
        return power;
    }

    public void setPower(String power) {
        this.power = power;
    }

    public String getToughness() {
        return toughness;
    }

    public void setToughness(String toughness) {
        this.toughness = toughness;
    }

    public String getLoyalty() {
        return loyalty;
    }

    public void setLoyalty(String loyalty) {
        this.loyalty = loyalty;
    }

    public String getFlavorText() {
        return flavorText;
    }

    public void setFlavorText(String flavorText) {
        this.flavorText = flavorText;
    }

    public String getArtistName() {
        return artistName;
    }

    public void setArtistName(String artistName) {
        this.artistName = artistName;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getCmcOperator() {
        return cmcOperator;
    }

    public void setCmcOperator(String cmcOperator) {
        this.cmcOperator = cmcOperator;
    }

    public String getPowerOperator() {
        return powerOperator;
    }

    public void setPowerOperator(String powerOperator) {
        this.powerOperator = powerOperator;
    }

    public String getToughnessOperator() {
        return toughnessOperator;
    }

    public void setToughnessOperator(String toughnessOperator) {
        this.toughnessOperator = toughnessOperator;
    }

    public String getLoyaltyOperator() {
        return loyaltyOperator;
    }

    public void setLoyaltyOperator(String loyaltyOperator) {
        this.loyaltyOperator = loyaltyOperator;
    }

    public String getUniqueMode() {
        return uniqueMode;
    }

    public void setUniqueMode(String uniqueMode) {
        this.uniqueMode = uniqueMode;
    }

    public boolean isIncludeExtras() {
        return includeExtras;
    }

    public void setIncludeExtras(boolean includeExtras) {
        this.includeExtras = includeExtras;
    }

    public boolean isIncludeVariations() {
        return includeVariations;
    }

    public void setIncludeVariations(boolean includeVariations) {
        this.includeVariations = includeVariations;
    }

    public boolean isIncludeMultilingual() {
        return includeMultilingual;
    }

    public void setIncludeMultilingual(boolean includeMultilingual) {
        this.includeMultilingual = includeMultilingual;
    }
}
