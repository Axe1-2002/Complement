package com.hepl.axal.protocol.obep;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;




public final class OBEP {
    public static final int MAX_MESSAGE = 10000;

    private OBEP() {
    }

    public static String buildLogin(String login, String password) throws ProtocolException {
        return build("LOGIN", login, password);
    }

    public static String buildLogout() throws ProtocolException {
        return build("LOGOUT");
    }

    public static String buildGetAuthors() throws ProtocolException {
        return build("GET_AUTHORS");
    }

    public static String buildGetSubjects() throws ProtocolException {
        return build("GET_SUBJECTS");
    }

    public static String buildAddAuthor(String lastName, String firstName, String birthDate)
            throws ProtocolException {
        return build("ADD_AUTHOR", lastName, firstName, birthDate);
    }

    public static String buildAddSubject(String name) throws ProtocolException {
        return build("ADD_SUBJECT", name);
    }

    public static String buildAddBook(int authorId, int subjectId, String title, String isbn,
                                      int pageCount, int stockQuantity, double price,
                                      int publishYear) throws ProtocolException {
        return build("ADD_BOOK", Integer.toString(authorId), Integer.toString(subjectId), title,
                isbn, Integer.toString(pageCount), Integer.toString(stockQuantity),
                String.format(Locale.US, "%.2f", price), Integer.toString(publishYear));
    }

    public static List<String> decode(String message) throws ProtocolException {
        if (message == null || message.isEmpty() || !message.endsWith("#")) {
            throw new ProtocolException("Réponse du serveur invalide.");
        }

        String[] encodedFields = message.substring(0, message.length() - 1).split("#", -1);
        List<String> fields = new ArrayList<>(encodedFields.length);
        for (String encodedField : encodedFields) {
            if (encodedField.isEmpty()) {
                throw new ProtocolException("Réponse du serveur invalide.");
            }
            fields.add(unescape(encodedField));
        }
        return Collections.unmodifiableList(fields);
    }

    public static int responseStatus(String command, List<String> fields) {
        if (command == null || fields == null || fields.size() < 2
                || !command.equals(fields.get(0))) {
            return -1;
        }
        if ("ok".equals(fields.get(1))) return 1;
        if ("ko".equals(fields.get(1))) return 0;
        return -1;
    }

    public static int responseId(String command, List<String> fields) throws ProtocolException {
        if (responseStatus(command, fields) != 1 || fields.size() != 3) {
            throw new ProtocolException(errorMessage(fields));
        }
        int id = parseInteger(fields.get(2));
        if (id <= 0) throw new ProtocolException("L'opération a été refusée par le serveur.");
        return id;
    }

    public static List<Author> parseAuthors(List<String> fields) throws ProtocolException {
        validateResponse("GET_AUTHORS", fields, 3);
        int count = parseNonNegativeInteger(fields.get(2));
        if (fields.size() != 3 + count * 3) {
            throw new ProtocolException("Réponse des auteurs invalide.");
        }

        List<Author> authors = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int index = 3 + i * 3;
            int id = parsePositiveInteger(fields.get(index));
            String lastName = fields.get(index + 1);
            String firstName = fields.get(index + 2);
            if (utf8Length(lastName) >= 30 || utf8Length(firstName) >= 30) {
                throw new ProtocolException("Réponse des auteurs invalide.");
            }
            authors.add(new Author(id, lastName, firstName));
        }
        return Collections.unmodifiableList(authors);
    }

    public static List<Subject> parseSubjects(List<String> fields) throws ProtocolException {
        validateResponse("GET_SUBJECTS", fields, 3);
        int count = parseNonNegativeInteger(fields.get(2));
        if (fields.size() != 3 + count * 2) {
            throw new ProtocolException("Réponse des sujets invalide.");
        }

        List<Subject> subjects = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int index = 3 + i * 2;
            int id = parsePositiveInteger(fields.get(index));
            String name = fields.get(index + 1);
            if (utf8Length(name) >= 50) {
                throw new ProtocolException("Réponse des sujets invalide.");
            }
            subjects.add(new Subject(id, name));
        }
        return Collections.unmodifiableList(subjects);
    }

    private static String build(String command, String... fields) throws ProtocolException {
        StringBuilder request = new StringBuilder(command).append('#');
        for (String field : fields) {
            if (field == null || field.isEmpty()) {
                throw new ProtocolException("Les données saisies sont invalides.");
            }
            request.append(escape(field)).append('#');
        }
        if (utf8Length(request.toString()) > MAX_MESSAGE) {
            throw new ProtocolException("Requête trop longue.");
        }
        return request.toString();
    }

    private static String escape(String value) {
        return value.replace("%", "%25").replace("#", "%23");
    }

    private static String unescape(String value) throws ProtocolException {
        StringBuilder result = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (current != '%') {
                result.append(current);
            } else if (i + 2 < value.length() && value.charAt(i + 1) == '2'
                    && (value.charAt(i + 2) == '3' || value.charAt(i + 2) == '5')) {
                result.append(value.charAt(i + 2) == '3' ? '#' : '%');
                i += 2;
            } else {
                throw new ProtocolException("Réponse du serveur invalide.");
            }
        }
        return result.toString();
    }

    private static void validateResponse(String command, List<String> fields, int minimum)
            throws ProtocolException {
        if (responseStatus(command, fields) != 1 || fields.size() < minimum) {
            throw new ProtocolException("Réponse du serveur invalide.");
        }
    }

    private static int parseNonNegativeInteger(String value) throws ProtocolException {
        int result = parseInteger(value);
        if (result < 0) throw new ProtocolException("Réponse du serveur invalide.");
        return result;
    }

    private static int parsePositiveInteger(String value) throws ProtocolException {
        int result = parseInteger(value);
        if (result <= 0) throw new ProtocolException("Réponse du serveur invalide.");
        return result;
    }

    private static int parseInteger(String value) throws ProtocolException {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw new ProtocolException("Réponse du serveur invalide.");
        }
    }

    private static String errorMessage(List<String> fields) {
        return fields != null && fields.size() > 2
                ? fields.get(2) : "Réponse du serveur invalide.";
    }

    private static int utf8Length(String value) {
        return value.getBytes(StandardCharsets.UTF_8).length;
    }

    public static final class Author {
        public final int id;
        public final String lastName;
        public final String firstName;

        private Author(int id, String lastName, String firstName) {
            this.id = id;
            this.lastName = lastName;
            this.firstName = firstName;
        }

        @Override
        public String toString() {
            return firstName + " " + lastName;
        }
    }

    public static final class Subject {
        public final int id;
        public final String name;

        private Subject(int id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public static final class ProtocolException extends Exception {
        private static final long serialVersionUID = 1L;

        public ProtocolException(String message) {
            super(message);
        }
    }
}
