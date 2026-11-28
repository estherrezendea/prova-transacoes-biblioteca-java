package biblioteca;

import biblioteca.cli.Command;
import biblioteca.cli.Console;
import biblioteca.data.Library;
import biblioteca.model.Book;
import biblioteca.model.Loan;
import biblioteca.model.Member;
import biblioteca.service.LibraryService;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public final class Main {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public static void main(String[] args) {
        Library library;
        try {
            library = Library.persistent(Path.of("data", "loans.csv"));
        } catch (IOException | IllegalStateException exception) {
            Console.error("Não foi possível iniciar a biblioteca: " + exception.getMessage());
            return;
        }
        LibraryService service = new LibraryService(library);
        Scanner scanner = new Scanner(System.in);

        showWelcome();

        while (true) {
            Console.prompt();
            if (!scanner.hasNextLine()) {
                return;
            }

            Optional<Command> parsed = Command.parse(scanner.nextLine());
            if (parsed.isEmpty()) {
                continue;
            }
            Command command = parsed.get();

            switch (command.name()) {
                case "ajuda" -> showHelp();
                case "listar" -> showCatalog(service);
                case "membros" -> showMembers(service, command);
                case "sair" -> {
                    Console.info("Até mais.");
                    return;
                }
                case "buscar" -> showSearch(service, command);
                case "emprestar" -> borrowBook(service, command);
                case "devolver" -> returnBook(service, command);
                case "membro" -> showMember(service, command);
                case "atrasados" -> showOverdueLoans(service, command);
                default -> Console.error("não conheço o comando '" + command.name() + "'. Tente 'ajuda'.");
            }
        }
    }

    private static void showWelcome() {
        Console.title("Biblioteca");
        Console.info("Digite 'listar' para ver os livros ou 'membros' para ver os leitores.");
        Console.info("Digite 'ajuda' para ver os outros comandos e 'sair' para encerrar.");
    }

    private static void showHelp() {
        Console.title("Comandos");
        Console.table(
                List.of("comando", "o que faz"),
                List.of(
                        List.of("listar", "mostra o acervo e os IDs dos livros"),
                        List.of("buscar <termo>", "procura por título, autor ou gênero"),
                        List.of("membros", "mostra os nomes e IDs dos membros"),
                        List.of("membro <id>", "mostra os empréstimos ativos de um membro"),
                        List.of("emprestar <livro> <membro>", "empresta um exemplar"),
                        List.of("devolver <livro> <membro>", "devolve um exemplar"),
                        List.of("atrasados", "mostra os empréstimos em atraso"),
                        List.of("ajuda", "mostra esta lista"),
                        List.of("sair", "encerra o programa")));
        Console.info("Para emprestar ou devolver, use os IDs mostrados em 'listar' e 'membros'. Ex.: emprestar 2 4");
    }

    private static void showCatalog(LibraryService service) {
        showBooks(service, "Acervo", service.catalog());
    }

    private static void showMembers(LibraryService service, Command command) {
        if (!command.arguments().isEmpty()) {
            Console.error("Uso: membros");
            return;
        }

        Console.title("Membros cadastrados");
        List<List<String>> rows = new ArrayList<>();
        for (Member member : service.members()) {
            rows.add(List.of(String.valueOf(member.id()), member.name()));
        }
        Console.table(List.of("id", "nome"), rows);
    }

    private static void showSearch(LibraryService service, Command command) {
        String term = String.join(" ", command.arguments());

        if (term.isBlank()) {
            Console.error("Uso: buscar <termo>");
            return;
        }

        List<Book> books = service.search(term);

        if (books.isEmpty()) {
            Console.info("Nenhum livro encontrado para: " + term);
            return;
        }

        showBooks(service, "Resultados da busca", books);
    }

    private static void showBooks(LibraryService service, String title, List<Book> books) {
        Console.title(title);
        List<List<String>> rows = new ArrayList<>();
        for (Book book : books) {
            rows.add(List.of(
                    String.valueOf(book.id()),
                    book.title(),
                    book.author(),
                    book.genre(),
                    String.valueOf(service.availableCopies(book))));
        }
        Console.table(List.of("id", "título", "autor", "gênero", "disponíveis"), rows);
    }

    private static void borrowBook(LibraryService service, Command command) {
        if (command.arguments().size() != 2) {
            Console.error("Uso: emprestar <livro> <membro>");
            if (command.arguments().isEmpty()) {
                Console.info("Use 'listar' para ver os IDs dos livros e 'membros' para ver os IDs dos membros.");
            }
            return;
        }

        try {
            int bookId = Integer.parseInt(command.arguments().get(0));
            int memberId = Integer.parseInt(command.arguments().get(1));

            Loan loan = service.borrow(bookId, memberId);

            Book book = service.getBook(bookId);
            Member member = service.getMember(memberId);

            Console.info("Empréstimo realizado com sucesso.");
            Console.info("Livro: " + book.title());
            Console.info("Membro: " + member.name());
            Console.info("Devolução prevista: "
                    + service.dueDate(loan).format(DATE_FORMATTER));

        } catch (UncheckedIOException exception) {
            Console.error(exception.getMessage());
        } catch (NumberFormatException exception) {
            Console.error("Os IDs do livro e do membro devem ser números inteiros.");

        } catch (IllegalArgumentException | IllegalStateException exception) {
            Console.error(exception.getMessage());
        }
    }

    private static void returnBook(LibraryService service, Command command) {
        if (command.arguments().size() != 2) {
            Console.error("Uso: devolver <livro> <membro>");
            if (command.arguments().isEmpty()) {
                Console.info("Use 'listar' para ver os IDs dos livros e 'membros' para ver os IDs dos membros.");
            }
            return;
        }

        try {
            int bookId = Integer.parseInt(command.arguments().get(0));
            int memberId = Integer.parseInt(command.arguments().get(1));

            Loan loan = service.returnBook(bookId, memberId);

            Book book = service.getBook(bookId);
            Member member = service.getMember(memberId);

            Console.info("Devolução realizada com sucesso.");
            Console.info("Livro: " + book.title());
            Console.info("Membro: " + member.name());
            Console.info("Data da devolução: "
                    + loan.returnedAt().format(DATE_FORMATTER));

        } catch (UncheckedIOException exception) {
            Console.error(exception.getMessage());
        } catch (NumberFormatException exception) {
            Console.error("Os IDs do livro e do membro devem ser números inteiros.");

        } catch (IllegalArgumentException | IllegalStateException exception) {
            Console.error(exception.getMessage());
        }
    }

    private static void showMember(LibraryService service, Command command) {
        if (command.arguments().size() != 1) {
            Console.error("Uso: membro <id>");
            return;
        }

        try {
            int memberId = Integer.parseInt(command.arguments().get(0));

            Member member = service.getMember(memberId);

            List<Loan> loans = service.activeLoans(memberId);

            Console.title("Membro: " + member.name());

            if (loans.isEmpty()) {
                Console.info("O membro não possui empréstimos ativos.");
                return;
            }

            List<List<String>> rows = new ArrayList<>();

            for (Loan loan : loans) {
                Book book = service.getBook(loan.bookId());

                String status = service.isOverdue(loan)
                        ? "Atrasado"
                        : "No prazo";

                rows.add(List.of(
                        String.valueOf(book.id()),
                        book.title(),
                        service.dueDate(loan).format(DATE_FORMATTER),
                        status
                ));
            }

            Console.table(
                    List.of("id", "livro", "devolução prevista", "situação"),
                    rows
            );

        } catch (NumberFormatException exception) {
            Console.error("O ID do membro deve ser um número inteiro.");

        } catch (IllegalArgumentException exception) {
            Console.error(exception.getMessage());
        }
    }

    private static void showOverdueLoans(LibraryService service, Command command) {
        if (!command.arguments().isEmpty()) {
            Console.error("Uso: atrasados");
            return;
        }

        Console.title("Empréstimos atrasados");
        List<Loan> loans = service.overdueLoans();
        if (loans.isEmpty()) {
            Console.info("Não há empréstimos atrasados.");
            Console.info("Total de empréstimos atrasados: 0");
            return;
        }

        List<List<String>> rows = new ArrayList<>();
        for (Loan loan : loans) {
            Member member = service.getMember(loan.memberId());
            Book book = service.getBook(loan.bookId());
            rows.add(List.of(
                    member.name(),
                    book.title(),
                    service.dueDate(loan).format(DATE_FORMATTER),
                    String.valueOf(service.overdueDays(loan))));
        }

        Console.table(List.of("membro", "livro", "devolução prevista", "dias de atraso"), rows);
        Console.info("Total de empréstimos atrasados: " + loans.size());
    }
}
