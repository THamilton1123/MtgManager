package com.magMan.entity;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import org.hibernate.annotations.GenericGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Represents an authenticated application user backed by AWS Cognito.
 *
 * @author thamilton12
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO, generator = "native")
    @GenericGenerator(name = "native", strategy = "native")
    private int id;

    @Column(name = "cognito_sub", nullable = false, unique = true)
    private String cognitoSub;

    @Column(name = "user_name", nullable = false, unique = true)
    private String userName;

    @Column(name = "email")
    private String email;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JsonManagedReference
    private List<Card> cards = new ArrayList<>();

    /**
     * Instantiates a new User.
     */
    public User() {
    }

    /**
     * Instantiates a new User with Cognito identity attributes.
     *
     * @param cognitoSub the unique AWS Cognito subject UUID ({@code sub})
     * @param userName   the AWS Cognito username ({@code cognito:username})
     * @param email      the user's email address
     */
    public User(String cognitoSub, String userName, String email) {
        this.cognitoSub = cognitoSub;
        this.userName = userName;
        this.email = email;
    }

    /**
     * Adds a {@link Card} to this user's collection and sets the back-reference.
     *
     * @param card the card to add
     */
    public void addCard(Card card) {
        cards.add(card);
        card.setUser(this);
    }

    /**
     * Removes a {@link Card} from this user's collection and clears the back-reference.
     *
     * @param card the card to remove
     */
    public void removeCard(Card card) {
        cards.remove(card);
        card.setUser(null);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCognitoSub() {
        return cognitoSub;
    }

    public void setCognitoSub(String cognitoSub) {
        this.cognitoSub = cognitoSub;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public List<Card> getCards() {
        return cards;
    }

    public void setCards(List<Card> cards) {
        this.cards = cards;
    }

    @Override
    public String toString() {
        return "User{" +
                "id=" + id +
                ", cognitoSub='" + cognitoSub + '\'' +
                ", userName='" + userName + '\'' +
                ", email='" + email + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof User)) {
            return false;
        }
        User other = (User) o;
        return cognitoSub != null && Objects.equals(cognitoSub, other.cognitoSub);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cognitoSub);
    }
}
