package biblioteca.data;

import biblioteca.model.Loan;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/** Lê e grava os registros de empréstimo */
public class LoanFileStorage {
    private static final String HEADER = "bookId,memberId,borrowedAt,returnedAt";
    private final Path path;

    public LoanFileStorage(Path path) {
        this.path = path.toAbsolutePath();
    }

    public List<Loan> read() throws IOException {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !HEADER.equals(lines.get(0))) {
            throw new IllegalStateException("Cabeçalho CSV inválido em " + path);
        }

        List<Loan> loans = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String[] fields = lines.get(i).split(",", -1);
            if (fields.length != 4) {
                throw invalidLine(i + 1, "esperados quatro campos");
            }
            try {
                int bookId = Integer.parseInt(fields[0]);
                int memberId = Integer.parseInt(fields[1]);
                LocalDate borrowedAt = LocalDate.parse(fields[2]);
                LocalDate returnedAt = fields[3].isEmpty() ? null : LocalDate.parse(fields[3]);
                loans.add(new Loan(bookId, memberId, borrowedAt, returnedAt));
            } catch (NumberFormatException | DateTimeParseException exception) {
                throw new IllegalStateException("CSV inválido na linha " + (i + 1) + " de " + path
                        + ": ID ou data inválida", exception);
            }
        }
        return loans;
    }

    public void write(List<Loan> loans) throws IOException {
        Path parent = path.getParent();
        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, "loans-", ".tmp");
        try {
            List<String> lines = new ArrayList<>();
            lines.add(HEADER);
            for (Loan loan : loans) {
                lines.add(loan.bookId() + "," + loan.memberId() + "," + loan.borrowedAt()
                        + "," + (loan.returnedAt() == null ? "" : loan.returnedAt()));
            }
            Files.write(temporary, lines, StandardCharsets.UTF_8);
            try {
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                throw new IOException("O sistema de arquivos não permite substituir o CSV atomicamente: "
                        + path, exception);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private IllegalStateException invalidLine(int number, String reason) {
        return new IllegalStateException("CSV inválido na linha " + number + " de " + path + ": " + reason);
    }
}
