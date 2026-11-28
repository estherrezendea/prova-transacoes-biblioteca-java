package biblioteca.service;

import biblioteca.data.Library;
import biblioteca.model.Book;
import biblioteca.model.Loan;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LibraryServiceTest {
    private final Library library = new Library();
    private final LibraryService service = new LibraryService(library);

    @Test
    void disponibilidadeDescontaApenasEmprestimosAtivos() {
        Book duna = service.getBook(1);
        assertEquals(1, service.availableCopies(duna));
        library.addLoan(new Loan(1, 4, LocalDate.now().minusDays(1), LocalDate.now()));
        assertEquals(1, service.availableCopies(duna));
    }

    @Test
    void buscaPorTituloAutorEGeneroIgnoraAcentosECaixa() {
        assertEquals("Cem Anos de Solidão", service.search("solidao").get(0).title());
        assertEquals("Ensaio sobre a Cegueira", service.search("SARAMAGO").get(0).title());
        assertTrue(service.search("ficcao cientifica").size() > 1);
        assertTrue(service.search("termo inexistente").isEmpty());
    }

    @Test
    void emprestimoAtualizaDisponibilidadeEPrazo() {
        Loan loan = service.borrow(2, 4);
        assertEquals(LocalDate.now().plusDays(14), service.dueDate(loan));
        assertEquals(1, service.availableCopies(service.getBook(2)));
        assertEquals(List.of(loan), service.activeLoans(4));
    }

    @Test
    void recusaLivroSemExemplar() {
        assertEquals("Não há exemplares disponíveis.",
                assertThrows(IllegalStateException.class, () -> service.borrow(6, 4)).getMessage());
    }

    @Test
    void recusaMembroComAtraso() {
        assertEquals("O membro possui empréstimos atrasados.",
                assertThrows(IllegalStateException.class, () -> service.borrow(2, 1)).getMessage());
    }

    @Test
    void recusaQuartoEmprestimo() {
        service.borrow(2, 4);
        service.borrow(3, 4);
        service.borrow(4, 4);
        assertThrows(IllegalStateException.class, () -> service.borrow(5, 4));
        assertEquals(3, service.activeLoans(4).size());
    }

    @Test
    void devolucaoLiberaExemplarEPreservaHistorico() {
        Loan returned = service.returnBook(6, 2);
        assertEquals(LocalDate.now(), returned.returnedAt());
        assertTrue(service.activeLoans(2).isEmpty());
        assertEquals(1, service.availableCopies(service.getBook(6)));
        assertTrue(library.loans().contains(returned));
        assertThrows(IllegalStateException.class, () -> service.returnBook(6, 2));
    }

    @Test
    void devolucaoExigeEmprestimoDoMesmoMembro() {
        assertThrows(IllegalStateException.class, () -> service.returnBook(6, 4));
    }

    @Test
    void atrasoComecaNoDiaSeguinteAoVencimento() {
        Loan dueToday = new Loan(2, 4, LocalDate.now().minusDays(14));
        Loan overdue = new Loan(3, 4, LocalDate.now().minusDays(15));
        assertFalse(service.isOverdue(dueToday));
        assertTrue(service.isOverdue(overdue));
        assertEquals(1, service.overdueDays(overdue));
    }

    @Test
    void relatorioMostraSomenteEmprestimosAtivosAtrasados() {
        assertEquals(1, service.overdueLoans().size());
        service.returnBook(5, 1);
        assertTrue(service.overdueLoans().isEmpty());
        assertDoesNotThrow(() -> service.borrow(2, 1));
    }

    @Test
    void idsInexistentesSaoRecusados() {
        assertEquals("Livro não encontrado.",
                assertThrows(IllegalArgumentException.class, () -> service.borrow(999, 4)).getMessage());
        assertEquals("Membro não encontrado.",
                assertThrows(IllegalArgumentException.class, () -> service.returnBook(6, 999)).getMessage());
    }
}
