package com.magMan.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import org.hibernate.annotations.GenericGenerator;

import java.util.*;

/**
 * A class to represent a MTG card.
 *
 * @author thamilton12
 */
@Entity
@Table(name="cards")
public class Card {

    @Id
    @GeneratedValue(strategy= GenerationType.AUTO, generator="native")
    @GenericGenerator(name="native",strategy="native")
    private int id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    @JsonBackReference
    private User user;

    @Column(name="cardName")
    private String cardName;
    @Column(name="cardCmc")
    private Integer cardCmc;
    @Column(name="cardType")
    private String cardType;
    @Column(name="cardRarity")
    private String cardRarity;
    @Column(name="cardSetCode")
    private String cardSetCode;
    @Column(name="cardSetType")
    private String cardSetType;
    @Column(name="cardLayout")
    private String cardLayout;
    @Column(name="cardIsVariation")
    private boolean cardIsVariation;
    @Column(name="cardOracleRulesText", columnDefinition="TEXT")
    private String cardOracleRulesText;
    @Column(name="cardLanguage")
    private String cardLanguage = "en";
    @Column(name="cardQuantity")
    private int cardQuantity;
    @Column(name="imageUrl")
    private String imageUrl;
    @Column(name="illustrationId")
    private String illustrationId;
    @Column(name="scryfallUuid")
    private String scryfallUuid;
    @Column(name="scryfallOracleId")
    private String scryfallOracleId;

    @OneToMany(mappedBy="card", cascade = CascadeType.ALL, orphanRemoval=true, fetch=FetchType.EAGER)
    @JsonManagedReference
    private List<Ruling> rulings = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "card_legalities",
            joinColumns = @JoinColumn(name = "card_id")
    )
    @MapKeyColumn(name = "format_name")
    @Column(name = "legality_status")
    private Map<String, String> legalities = new HashMap<>();

    /**
     * Instantiates a new Card.
     */
    public Card() {
    }

    /**
     * Instantiates a new Card.
     *
     * @param cardName     the card name
     * @param cardCmc      the card cmc
     * @param cardType     the card type
     * @param cardQuantity the card quantity
     */
    public Card(String cardName, Integer cardCmc, String cardType, int cardQuantity) {
        this.cardName = cardName;
        this.cardCmc = cardCmc;
        this.cardType = cardType;
        this.cardQuantity = cardQuantity;
    }

    /**
     * Add ruling.
     *
     * @param ruling the ruling
     */
    public void addRuling(Ruling ruling) {
        rulings.add(ruling);
        ruling.setCard(this);
    }

    /**
     * Remove ruling.
     *
     * @param ruling the ruling
     */
    public void removeRuling(Ruling ruling) {
        rulings.remove(ruling);
        ruling.setCard(null);
    }

    /**
     * Gets card id.
     *
     * @return the card id
     */
    public int getId() {
        return id;
    }

    /**
     * Sets card id.
     *
     * @param id the card id
     */
    public void setId(int id) {
        this.id = id;
    }

    /**
     * Gets user.
     *
     * @return the user
     */
    public User getUser() { return user; }

    /**
     * Sets user.
     *
     * @param user the user
     */
    public void setUser(User user) { this.user = user; }

    /**
     * Gets card name.
     *
     * @return the card name
     */
    public String getCardName() {
        return cardName;
    }

    /**
     * Sets card name.
     *
     * @param cardName the card name
     */
    public void setCardName(String cardName) {
        this.cardName = cardName;
    }

    /**
     * Gets card cmc.
     *
     * @return the card cmc
     */
    public Integer getCardCmc() {
        return cardCmc;
    }

    /**
     * Sets card cmc.
     *
     * @param cardCmc the card cmc
     */
    public void setCardCmc(Integer cardCmc) {
        this.cardCmc = cardCmc;
    }

    /**
     * Gets card type.
     *
     * @return the card type
     */
    public String getCardType() {
        return cardType;
    }

    /**
     * Sets card type.
     *
     * @param cardType the card type
     */
    public void setCardType(String cardType) {
        this.cardType = cardType;
    }

    /**
     * Gets card rarity.
     *
     * @return the card rarity
     */
    public String getCardRarity() {
        return cardRarity;
    }

    /**
     * Sets card rarity.
     *
     * @param cardRarity the card rarity
     */
    public void setCardRarity(String cardRarity) {
        this.cardRarity = cardRarity;
    }

    /**
     * Gets card set code.
     *
     * @return the card set code
     */
    public String getCardSetCode() {
        return cardSetCode;
    }

    /**
     * Sets card set code.
     *
     * @param cardSetCode the card set code
     */
    public void setCardSetCode(String cardSetCode) {
        this.cardSetCode = cardSetCode;
    }

    /**
     * Gets card set type.
     *
     * @return the card set type
     */
    public String getCardSetType() {
        return cardSetType;
    }

    /**
     * Sets card set type.
     *
     * @param cardSetType the card set type
     */
    public void setCardSetType(String cardSetType) {
        this.cardSetType = cardSetType;
    }

    /**
     * Gets card layout.
     *
     * @return the card layout
     */
    public String getCardLayout() {
        return cardLayout;
    }

    /**
     * Sets card layout.
     *
     * @param cardLayout the card layout
     */
    public void setCardLayout(String cardLayout) {
        this.cardLayout = cardLayout;
    }

    /**
     * Is card is variation boolean.
     *
     * @return the boolean
     */
    public boolean isCardIsVariation() {
        return cardIsVariation;
    }

    /**
     * Sets card is variation.
     *
     * @param cardIsVariation the card is variation
     */
    public void setCardIsVariation(boolean cardIsVariation) {
        this.cardIsVariation = cardIsVariation;
    }

    /**
     * Gets card oracle rules text.
     *
     * @return the card oracle rules text
     */
    public String getCardOracleRulesText() {
        return cardOracleRulesText;
    }

    /**
     * Sets card oracle rules text.
     *
     * @param cardOracleRulesText the card oracle rules text
     */
    public void setCardOracleRulesText(String cardOracleRulesText) {
        this.cardOracleRulesText = cardOracleRulesText;
    }

    /**
     * Gets card language.
     *
     * @return the card language
     */
    public String getCardLanguage() {
        return cardLanguage;
    }

    /**
     * Sets card language.
     *
     * @param cardLanguage the card language
     */
    public void setCardLanguage(String cardLanguage) {
        this.cardLanguage = cardLanguage;
    }

    /**
     * Gets card quantity.
     *
     * @return the card quantity
     */
    public int getCardQuantity() {
        return cardQuantity;
    }

    /**
     * Sets card quantity.
     *
     * @param cardQuantity the card quantity
     */
    public void setCardQuantity(int cardQuantity) {
        this.cardQuantity = cardQuantity;
    }

    /**
     * Gets image url.
     *
     * @return the image url
     */
    public String getImageUrl() {
        return imageUrl;
    }

    /**
     * Sets image url.
     *
     * @param imageUrl the image url
     */
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    /**
     * Gets illustration id.
     *
     * @return the illustration id
     */
    public String getIllustrationId() {
        return illustrationId;
    }

    /**
     * Sets illustration id.
     *
     * @param illustrationId the illustration id
     */
    public void setIllustrationId(String illustrationId) {
        this.illustrationId = illustrationId;
    }

    /**
     * Gets scryfallUuid.
     *
     * @return the scryfallUuid
     */
    public String getScryfallUuid() {
        return scryfallUuid;
    }

    /**
     * Sets scryfallUuid.
     *
     * @param scryfallUuid the scryfallUuid
     */
    public void setScryfallUuid(String scryfallUuid) {
        this.scryfallUuid = scryfallUuid;
    }

    /**
     * Gets scryfall oracle id.
     *
     * @return the scryfall oracle id
     */
    public String getScryfallOracleId() {
        return scryfallOracleId;
    }

    /**
     * Sets scryfall oracle id.
     *
     * @param scryfallOracleId the scryfall oracle id
     */
    public void setScryfallOracleId(String scryfallOracleId) {
        this.scryfallOracleId = scryfallOracleId;
    }

    /**
     * Gets rulings.
     *
     * @return the rulings
     */
    public List<Ruling> getRulings() {
        return rulings;
    }

    /**
     * Sets rulings.
     *
     * @param rulings the rulings
     */
    public void setRulings(List<Ruling> rulings) {
        this.rulings = rulings;
    }

    /**
     * Gets legalities.
     *
     * @return the legalities
     */
    public Map<String, String> getLegalities() {
        return legalities;
    }

    /**
     * Sets legalities.
     *
     * @param legalities the legalities
     */
    public void setLegalities(Map<String, String> legalities) {
        this.legalities = legalities;
    }

    @Override
    public String toString() {
        return "Card{" +
                "id=" + id +
                ", userId=" + (user != null ? user.getId() : null) +
                ", cardName='" + cardName + '\'' +
                ", cardCmc=" + cardCmc +
                ", cardType='" + cardType + '\'' +
                ", cardRarity='" + cardRarity + '\'' +
                ", cardSetCode='" + cardSetCode + '\'' +
                ", cardSetType='" + cardSetType + '\'' +
                ", cardLayout='" + cardLayout + '\'' +
                ", cardIsVariation=" + cardIsVariation +
                ", cardLanguage='" + cardLanguage + '\'' +
                ", cardQuantity=" + cardQuantity +
                ", imageUrl='" + imageUrl + '\'' +
                ", illustrationId='" + illustrationId + '\'' +
                ", scryfallUuid='" + scryfallUuid + '\'' +
                ", scryfallOracleId='" + scryfallOracleId + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Card)) {
            return false;
        }

        Card other = (Card) o;
        return scryfallUuid != null
                && Objects.equals(scryfallUuid, other.scryfallUuid)
                && Objects.equals(user, other.user);
    }

    @Override
    public int hashCode() {
        return Objects.hash(scryfallUuid, user);
    }

}
