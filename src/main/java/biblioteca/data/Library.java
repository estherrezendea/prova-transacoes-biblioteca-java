package biblioteca.data;

import biblioteca.model.Book;
import biblioteca.model.Loan;
import biblioteca.model.Member;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Guarda os livros, membros e empréstimos da biblioteca.
 *
 * <p>Livros e membros são fixos. Os empréstimos ficam em memória e, quando a
 * biblioteca é aberta com {@link #persistent(Path)}, também são salvos em CSV.
 * Ao carregar o arquivo, a classe verifica a consistência dos registros.
 */
public class Library {

    private final List<Book> books = List.of(
            new Book(1, "Duna", "Frank Herbert", "Ficção Científica", 3),
            new Book(2, "Ensaio sobre a Cegueira", "José Saramago", "Romance", 2),
            new Book(3, "Memórias Póstumas de Brás Cubas", "Machado de Assis", "Romance", 4),
            new Book(4, "Cem Anos de Solidão", "Gabriel García Márquez", "Realismo Mágico", 2),
            new Book(5, "O Hobbit", "J. R. R. Tolkien", "Fantasia", 3),
            new Book(6, "Neuromancer", "William Gibson", "Ficção Científica", 1),
            new Book(7, "A Revolução dos Bichos", "George Orwell", "Fábula", 2),
            new Book(8, "O Cortiço", "Aluísio Azevedo", "Naturalismo", 1),
            new Book(9, "Vidas Secas", "Graciliano Ramos", "Romance", 2),
            new Book(10, "Fahrenheit 451", "Ray Bradbury", "Ficção Científica", 1),
            new Book(11, "O Nome do Vento", "Patrick Rothfuss", "Fantasia", 2),
            new Book(12, "Torto Arado", "Itamar Vieira Junior", "Romance", 3));

    private final List<Member> members = List.of(
            new Member(1, "Ana Prado"),
            new Member(2, "Bruno Sales"),
            new Member(3, "Carla Nunes"),
            new Member(4, "Diego Farias"));

    private final List<Loan> loans = new ArrayList<>(List.of(
            new Loan(1, 1, LocalDate.now().minusDays(3)),
            new Loan(5, 1, LocalDate.now().minusDays(20)),
            new Loan(6, 2, LocalDate.now().minusDays(5)),
            new Loan(1, 3, LocalDate.now().minusDays(10))));
    private LoanFileStorage storage;

    /** Mantém os dados iniciais somente em memória. */
    public Library() {
    }

    /** Carrega o arquivo existente ou, se ele não existir, grava os quatro empréstimos iniciais. */
    public static Library persistent(Path path) throws IOException {
        Library library = new Library();
        LoanFileStorage storage = new LoanFileStorage(path);
        if (Files.exists(path)) {
            List<Loan> loaded = storage.read();
            library.validateLoaded(loaded);
            library.loans.clear();
            library.loans.addAll(loaded);
        } else if (Files.notExists(path)) {
            storage.write(library.loans);
        } else {
            throw new IOException("Não foi possível verificar o arquivo de empréstimos: " + path);
        }
        library.storage = storage;
        return library;
    }

    private void validateLoaded(List<Loan> loaded) {
        Map<Integer, Integer> activeByBook = new HashMap<>();
        Map<Integer, Integer> activeByMember = new HashMap<>();
        for (int i = 0; i < loaded.size(); i++) {
            Loan loan = loaded.get(i);
            Book book = findBook(loan.bookId()).orElse(null);
            if (book == null) {
                throw new IllegalStateException("Livro inexistente na linha " + (i + 2));
            }
            if (findMember(loan.memberId()).isEmpty()) {
                throw new IllegalStateException("Membro inexistente na linha " + (i + 2));
            }
            if (loan.returnedAt() != null && loan.returnedAt().isBefore(loan.borrowedAt())) {
                throw new IllegalStateException("Devolução anterior ao empréstimo na linha " + (i + 2));
            }
            if (loan.returnedAt() == null) {
                if (activeByBook.merge(book.id(), 1, Integer::sum) > book.copies()) {
                    throw new IllegalStateException("Empréstimos ativos excedem os exemplares na linha " + (i + 2));
                }
                if (activeByMember.merge(loan.memberId(), 1, Integer::sum) > 3) {
                    throw new IllegalStateException("Membro excede três empréstimos ativos na linha " + (i + 2));
                }
            }
        }
    }

    public List<Book> books() {
        return books;
    }

    public List<Member> members() {
        return members;
    }

    public List<Loan> loans() {
        return List.copyOf(loans);
    }

    public void addLoan(Loan loan) {
        List<Loan> updated = new ArrayList<>(loans);
        updated.add(loan);
        saveThenReplace(updated);
    }

    public void replaceLoan(Loan oldLoan, Loan newLoan) {
        int index = loans.indexOf(oldLoan);
        if (index < 0) {
            throw new IllegalArgumentException("Empréstimo não encontrado.");
        }
        List<Loan> updated = new ArrayList<>(loans);
        updated.set(index, newLoan);
        saveThenReplace(updated);
    }

    private void saveThenReplace(List<Loan> updated) {
        if (storage != null) {
            try {
                storage.write(updated);
            } catch (IOException exception) {
                throw new UncheckedIOException("Não foi possível salvar os empréstimos: "
                        + exception.getMessage(), exception);
            }
        }
        loans.clear();
        loans.addAll(updated);
    }

    public Optional<Book> findBook(int id) {
        return books.stream().filter(book -> book.id() == id).findFirst();
    }

    public Optional<Member> findMember(int id) {
        return members.stream().filter(member -> member.id() == id).findFirst();
    }
}
