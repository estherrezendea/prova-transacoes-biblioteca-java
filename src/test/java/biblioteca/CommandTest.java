package biblioteca;

import biblioteca.cli.Command;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommandTest {
    @Test
    void separaComandoDeArgumentosIgnorandoEspacosECaixa() {
        Command command = Command.parse("  EMPRESTAR   2  4 ").orElseThrow();
        assertEquals("emprestar", command.name());
        assertEquals(List.of("2", "4"), command.arguments());
    }

    @Test
    void linhaVaziaNaoProduzComando() {
        assertTrue(Command.parse("   ").isEmpty());
    }
}
