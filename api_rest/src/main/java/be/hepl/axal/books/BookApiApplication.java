package be.hepl.axal.books;

import be.hepl.axal.books.api.ApiServer;
import be.hepl.axal.books.config.AppConfig;

public class BookApiApplication {
    public static void main(String[] args) throws java.io.IOException, java.sql.SQLException {
        AppConfig config = new AppConfig("application.properties");
        ApiServer server = new ApiServer(config);
        server.start();
    }
}
