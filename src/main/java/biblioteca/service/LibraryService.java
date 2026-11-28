package biblioteca.service;

import biblioteca.data.Library;
import biblioteca.model.Book;
import biblioteca.model.Loan;
import biblioteca.model.Member;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

/**
 * Onde moram as regras da biblioteca.
 *
 * <p>Nada aqui dentro imprime na tela nem lê do teclado.
 * Esta classe recebe perguntas e devolve dados. Quem conversa com o usuário é a
 * camada de {@code cli}.
 */
public class LibraryService {

    private static final int LOAN_PERIOD_DAYS = 14;
    private static final int MAX_ACTIVE_LOANS = 3;

    private final Library library;

    public LibraryService(Library library) {
        this.library = library;
    }

    /**
     * O acervo inteiro, na ordem em que está cadastrado.
     */
    public List<Book> catalog() {
        return library.books();
    }

    /** Membros cadastrados, na ordem em que estão armazenados. */
    public List<Member> members() {
        return library.members();
    }

    public int availableCopies(Book book) {
        long borrowedCopies = library.loans().stream()
                .filter(loan -> loan.bookId() == book.id())
                .filter(loan -> loan.returnedAt() == null)
                .count();
        return book.copies() - (int) borrowedCopies;
    }

    public List<Book> search(String term) {
        String normalizedTerm = normalize(term);

        if (normalizedTerm.isBlank()) {
            return List.of();
        }

        return library.books().stream()
                .filter(book ->
                        normalize(book.title()).contains(normalizedTerm)
                                || normalize(book.author()).contains(normalizedTerm)
                                || normalize(book.genre()).contains(normalizedTerm))
                .toList();
    }

    private String normalize(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    public List<Loan> activeLoans(int memberId) {
        return library.loans().stream()
                .filter(loan -> loan.memberId() == memberId)
                .filter(loan -> loan.returnedAt() == null)
                .toList();
    }

    public LocalDate dueDate(Loan loan) {
        return loan.borrowedAt().plusDays(LOAN_PERIOD_DAYS);
    }

    public boolean isOverdue(Loan loan) {
        return loan.returnedAt() == null && dueDate(loan).isBefore(LocalDate.now());
    }

    public List<Loan> overdueLoans() {
        return library.loans().stream()
                .filter(this::isOverdue)
                .toList();
    }

    public long overdueDays(Loan loan) {
        if (!isOverdue(loan)) {
            return 0;
        }
        return ChronoUnit.DAYS.between(dueDate(loan), LocalDate.now());
    }

    public Loan borrow(int bookId, int memberId) {
        Book book = getBook(bookId);
        getMember(memberId);

        if (availableCopies(book) <= 0) {
            throw new IllegalStateException(
                    "Não há exemplares disponíveis.");
        }

        List<Loan> memberLoans = activeLoans(memberId);

        if (memberLoans.size() >= MAX_ACTIVE_LOANS) {
            throw new IllegalStateException(
                    "O membro atingiu o limite de 3 empréstimos ativos.");
        }

        if (memberLoans.stream().anyMatch(this::isOverdue)) {
            throw new IllegalStateException(
                    "O membro possui empréstimos atrasados.");
        }

        Loan loan = new Loan(bookId, memberId, LocalDate.now());

        library.addLoan(loan);

        return loan;
    }

    public Loan returnBook(int bookId, int memberId) {
        getBook(bookId);
        getMember(memberId);

        Loan activeLoan = activeLoans(memberId).stream()
                .filter(loan -> loan.bookId() == bookId)
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException(
                                "O membro não possui um empréstimo ativo deste livro."));

        Loan returnedLoan = new Loan(
                activeLoan.bookId(),
                activeLoan.memberId(),
                activeLoan.borrowedAt(),
                LocalDate.now()
        );

        library.replaceLoan(activeLoan, returnedLoan);

        return returnedLoan;
    }

    public Member getMember(int memberId) {
        return library.findMember(memberId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Membro não encontrado."));
    }

    public Book getBook(int bookId) {
        return library.findBook(bookId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Livro não encontrado."));
    }
}
