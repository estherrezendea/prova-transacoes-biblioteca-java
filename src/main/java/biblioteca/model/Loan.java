package biblioteca.model;

import java.time.LocalDate;

/**
 * Um empréstimo.
 *
 * <p>Guarda quem pegou o livro, quando pegou e, se já houve devolução,
 * a data em que ela aconteceu.
 */
public record Loan(int bookId, int memberId, LocalDate borrowedAt, LocalDate returnedAt) {
    public Loan(int bookId, int memberId, LocalDate borrowedAt) {
        this(bookId, memberId, borrowedAt, null);
    }
}
