-- Démonstration du labo DACSC, à importer une seule fois dans une base MySQL vide.
CREATE TABLE authors (
    id INT AUTO_INCREMENT PRIMARY KEY,
    last_name VARCHAR(100) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    birth_date DATE
) ENGINE=InnoDB;

CREATE TABLE subjects (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE books (
    id INT AUTO_INCREMENT PRIMARY KEY,
    author_id INT NOT NULL,
    subject_id INT NOT NULL,
    title VARCHAR(200) NOT NULL,
    isbn VARCHAR(20) NOT NULL,
    page_count INT NOT NULL,
    stock_quantity INT NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    publish_year INT NOT NULL,
    FOREIGN KEY (author_id) REFERENCES authors(id),
    FOREIGN KEY (subject_id) REFERENCES subjects(id)
) ENGINE=InnoDB;

CREATE TABLE clients (
    id INT AUTO_INCREMENT PRIMARY KEY,
    last_name VARCHAR(100) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NULL
) ENGINE=InnoDB;

CREATE TABLE caddies (
    id INT AUTO_INCREMENT PRIMARY KEY,
    client_id INT NOT NULL,
    date DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    amount DECIMAL(10,2) NOT NULL DEFAULT 0,
    payed BOOLEAN NOT NULL DEFAULT FALSE,
    FOREIGN KEY (client_id) REFERENCES clients(id)
) ENGINE=InnoDB;

CREATE TABLE caddy_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    caddy_id INT NOT NULL,
    book_id INT NOT NULL,
    quantity INT NOT NULL,
    UNIQUE (caddy_id, book_id),
    FOREIGN KEY (caddy_id) REFERENCES caddies(id) ON DELETE CASCADE,
    FOREIGN KEY (book_id) REFERENCES books(id)
) ENGINE=InnoDB;

INSERT INTO authors (last_name, first_name, birth_date)
VALUES ('Hugo', 'Victor', '1802-02-26'), ('Martin', 'Léa', NULL);
INSERT INTO subjects (name) VALUES ('Roman'), ('Informatique');
INSERT INTO books (author_id, subject_id, title, isbn, page_count, stock_quantity, price, publish_year)
VALUES (1, 1, 'Les Misérables', 'DEMO-1', 1400, 20, 12.95, 1862),
       (2, 2, 'Apprendre Java', 'DEMO-2', 325, 10, 22.50, 2026),
       (2, 2, 'Bases de données', 'DEMO-3', 280, 0, 18.00, 2025);
