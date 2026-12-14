package mk.ukim.finki.autocare.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One question from the preset list the admin picks their two recovery questions from,
 * for example "Во кој град сте родени?". The list is fixed data, seeded at startup in every profile.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "security_questions")
public class SecurityQuestion extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String text;

    public SecurityQuestion(String text) {
        this.text = text;
    }
}
