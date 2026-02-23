import java.io.*;
import java.time.LocalDateTime;
import java.util.*;


class BookCatalogException extends Exception { public BookCatalogException(String m) { super(m); } }
class MalformedBookEntryException extends BookCatalogException { public MalformedBookEntryException(String m) { super(m); } }
class InsufficientArgumentsException extends Exception { public InsufficientArgumentsException(String m) { super(m); } }


public class LibraryBookTracker {
    static List<Book> inventory = new ArrayList<>();
    static int validRecords = 0, errorsEncountered = 0, searchResultsCount = 0, booksAddedCount = 0;
    static String logPath = "errors.log";

    public static void main(String[] args) {
        try {
            if (args.length < 2) throw new InsufficientArgumentsException("Fewer than two arguments.");
            File catalogFile = new File(args[0]);
            if (!catalogFile.exists()) catalogFile.createNewFile();

            
            Thread fileThread = new Thread(new FileReaderTask(catalogFile));
            fileThread.start();
            fileThread.join(); 

            Thread opThread = new Thread(new OperationAnalyzerTask(args[1], catalogFile));
            opThread.start();
            opThread.join(); 

            printStatistics();
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
        } finally {
            System.out.println("\nThank you for using the Multi-Threaded Library Book Tracker.");
        }
    }

    private static void printStatistics() {
        System.out.println("\n--- Statistics ---");
        System.out.println("Valid records processed: " + validRecords);
        System.out.println("Search results found: " + searchResultsCount);
        System.out.println("Books added: " + booksAddedCount);
        System.out.println("Errors encountered: " + errorsEncountered);
    }

    static synchronized void logError(String text, Exception e) {
        try (PrintWriter out = new PrintWriter(new FileWriter(logPath, true))) {
            out.printf("[%s] ERROR: \"%s\" - %s%n", LocalDateTime.now(), text, e.getMessage());
        } catch (IOException ignored) {}
    }
}


class FileReaderTask implements Runnable {
    private File file;
    public FileReaderTask(File file) { this.file = file; }
    public void run() {
        try (Scanner sc = new Scanner(file)) {
            while (sc.hasNextLine()) {
                String line = sc.nextLine().trim();
                if (line.isEmpty()) continue;
                try {
                    LibraryBookTracker.inventory.add(Book.parse(line));
                    LibraryBookTracker.validRecords++;
                } catch (Exception e) {
                    LibraryBookTracker.errorsEncountered++;
                    LibraryBookTracker.logError(line, e);
                }
            }
        } catch (FileNotFoundException ignored) {}
    }
}


class OperationAnalyzerTask implements Runnable {
    private String op; private File file;
    public OperationAnalyzerTask(String op, File file) { this.op = op; this.file = file; }
    public void run() {
        if (op.contains(":")) {
            try {
                Book b = Book.parse(op);
                LibraryBookTracker.inventory.add(b);
                Collections.sort(LibraryBookTracker.inventory, (b1, b2) -> b1.title.compareTo(b2.title));
                try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
                    for (Book bk : LibraryBookTracker.inventory) pw.println(bk.title + ":" + bk.author + ":" + bk.isbn + ":" + bk.copies);
                }
                LibraryBookTracker.booksAddedCount = 1;
            } catch (Exception ignored) {}
        } else {
            for (Book b : LibraryBookTracker.inventory) {
                if (b.title.toLowerCase().contains(op.toLowerCase()) || b.isbn.equals(op)) {
                    System.out.printf("%-30s %-20s %-15s %5d%n", b.title, b.author, b.isbn, b.copies);
                    LibraryBookTracker.searchResultsCount++;
                }
            }
        }
    }
}

class Book {
    String title, author, isbn; int copies;
    public Book(String t, String a, String i, int c) { title=t; author=a; isbn=i; copies=c; }
    public static Book parse(String l) throws Exception {
        String[] p = l.split(":");
        if (p.length != 4) throw new Exception("Incomplete fields.");
        return new Book(p[0].trim(), p[1].trim(), p[2].trim(), Integer.parseInt(p[3].trim()));
    }
}