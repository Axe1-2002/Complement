package be.hepl.axal.books.api;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.sql.SQLException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpServer;

import be.hepl.axal.books.auth.TokenManager;
import be.hepl.axal.books.config.AppConfig;
import be.hepl.axal.books.config.Database;
import be.hepl.axal.books.controller.AuthController;
import be.hepl.axal.books.controller.AuthorController;
import be.hepl.axal.books.controller.BookController;
import be.hepl.axal.books.controller.CartController;
import be.hepl.axal.books.controller.SubjectController;
import be.hepl.axal.books.repository.AuthorRepository;
import be.hepl.axal.books.repository.BookRepository;
import be.hepl.axal.books.repository.CartRepository;
import be.hepl.axal.books.repository.ClientRepository;
import be.hepl.axal.books.repository.SubjectRepository;
import be.hepl.axal.books.repository.jdbc.JdbcAuthorRepository;
import be.hepl.axal.books.repository.jdbc.JdbcBookRepository;
import be.hepl.axal.books.repository.jdbc.JdbcCartRepository;
import be.hepl.axal.books.repository.jdbc.JdbcClientRepository;
import be.hepl.axal.books.repository.jdbc.JdbcSubjectRepository;
import be.hepl.axal.books.router.AuthRouter;
import be.hepl.axal.books.router.AuthorRouter;
import be.hepl.axal.books.router.BookRouter;
import be.hepl.axal.books.router.CartRouter;
import be.hepl.axal.books.router.NotFoundRouter;
import be.hepl.axal.books.router.SubjectRouter;
import be.hepl.axal.books.service.AuthService;
import be.hepl.axal.books.service.AuthorService;
import be.hepl.axal.books.service.BookService;
import be.hepl.axal.books.service.CartService;
import be.hepl.axal.books.service.MailSender;
import be.hepl.axal.books.service.SubjectService;

/**
 * Point d'assemblage de l'application.
 * Les dependances sont construites explicitement puis injectees par constructeur.
 */
public class ApiServer {
    private final AppConfig config;
    private HttpServer httpServer;
    private ExecutorService executor;
    private Database database;

    public ApiServer(AppConfig config) {
        this.config = config;
    }

    public void start() throws IOException, SQLException {
        // Infrastructure JDBC
        database = new Database(config);

        TokenManager tokenManager = new TokenManager();

        MailSender mailSender = new MailSender(config);

        ClientRepository clientRepository = new JdbcClientRepository(database);
        AuthService authService = new AuthService(clientRepository, tokenManager, mailSender);
        AuthController authController = new AuthController(authService);
        AuthRouter authRouter = new AuthRouter(authController);

        AuthorRepository authorRepository = new JdbcAuthorRepository(database);
        AuthorService authorService = new AuthorService(authorRepository);
        AuthorController authorController = new AuthorController(authorService);
        AuthorRouter authorRouter = new AuthorRouter(authorController);

        SubjectRepository subjectRepository = new JdbcSubjectRepository(database);
        SubjectService subjectService = new SubjectService(subjectRepository);
        SubjectController subjectController = new SubjectController(subjectService);
        SubjectRouter subjectRouter = new SubjectRouter(subjectController);

        BookRepository bookRepository = new JdbcBookRepository(database);
        BookService bookService = new BookService(bookRepository);
        BookController bookController = new BookController(bookService);
        BookRouter bookRouter = new BookRouter(bookController);

        CartRepository cartRepository = new JdbcCartRepository(database);
        CartService cartService = new CartService(cartRepository, clientRepository, mailSender);
        CartController cartController = new CartController(cartService);
        CartRouter cartRouter = new CartRouter(cartController, authController);

        httpServer = HttpServer.create(new InetSocketAddress(config.getHttpPort()), 0);
        httpServer.createContext("/api/auth", authRouter);
        httpServer.createContext("/api/authors", authorRouter);
        httpServer.createContext("/api/subjects", subjectRouter);
        httpServer.createContext("/api/books", bookRouter);
        httpServer.createContext("/api/cart", cartRouter);
        httpServer.createContext("/", new NotFoundRouter());

        executor = Executors.newFixedThreadPool(config.getHttpThreadPoolSize());
        httpServer.setExecutor(executor);
        httpServer.start();
        Runtime.getRuntime().addShutdownHook(new Thread(this::stop));
        System.out.println("Listening on http://localhost:" + config.getHttpPort() + "/api/books");
    }

    public void stop() {
        if (httpServer != null) {
            httpServer.stop(1);
        }

        if (executor != null) {
            executor.shutdown();
        }

        if (database != null) {
            database.close();
        }
    }
}
