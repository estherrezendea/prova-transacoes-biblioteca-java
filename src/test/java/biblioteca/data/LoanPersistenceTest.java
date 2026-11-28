package biblioteca.data;

import biblioteca.model.Loan;
import biblioteca.service.LibraryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LoanPersistenceTest {
    @TempDir Path tempDir;

    private Path file() {
        return tempDir.resolve("data").resolve("loans.csv");
    }

    @Test
    void primeiraExecucaoGravaEmprestimosIniciais() throws IOException {
        Library library = Library.persistent(file());
        assertEquals(new Library().loans(), library.loans());
        assertTrue(Files.exists(file()));
    }

    @Test
    void emprestimoEDevolucaoSobrevivemAoReinicio() throws IOException {
        LibraryService service = new LibraryService(Library.persistent(file()));
        Loan borrowed = service.borrow(2, 4);
        assertEquals(1, new LibraryService(Library.persistent(file())).activeLoans(4).size());

        Loan returned = service.returnBook(2, 4);
        Library reloaded = Library.persistent(file());
        assertEquals(borrowed.borrowedAt(), returned.borrowedAt());
        assertEquals(returned, reloaded.loans().get(4));
        assertTrue(new LibraryService(reloaded).activeLoans(4).isEmpty());
    }

    @Test
    void arquivoInvalidoNaoERecriado() throws IOException {
        Files.createDirectories(file().getParent());
        String invalid = "bookId,memberId,borrowedAt,returnedAt\n999,1,2020-01-01,\n";
        Files.writeString(file(), invalid, StandardCharsets.UTF_8);
        assertThrows(IllegalStateException.class, () -> Library.persistent(file()));
        assertEquals(invalid, Files.readString(file(), StandardCharsets.UTF_8));
    }

    @Test
    void falhaAoSalvarNaoConfirmaEmprestimoEmMemoria() throws IOException {
        Library library = Library.persistent(file());
        List<Loan> before = library.loans();
        Path savedDirectory = tempDir.resolve("saved-data");
        Files.move(file().getParent(), savedDirectory);
        Files.writeString(file().getParent(), "obstruction");

        assertThrows(UncheckedIOException.class, () -> new LibraryService(library).borrow(2, 4));
        assertEquals(before, library.loans());
        assertTrue(Files.exists(savedDirectory.resolve("loans.csv")));
    }
}
