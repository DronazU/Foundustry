package foundustry.core.game.data.database;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import foundustry.core.game.data.GameFiles;
import foundustry.log.Log;

import java.io.IOException;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public class UserManager {

    private static final int MIN_NICKNAME_LENGTH = 3;
    private static final int MAX_NICKNAME_LENGTH = 20;
    private static final int MIN_PASSWORD_LENGTH = 4;
    private static final int MAX_PASSWORD_LENGTH = 64;
    private static final String NICKNAME_PATTERN = "[A-Za-zА-Яа-яЁё0-9_-]+";

    private final Path usersFile;
    private final Map<String, User> users = new LinkedHashMap<>();
    private final SecureRandom random = new SecureRandom();

    private User currentUser;

    public static class User {
        public final String nickname;
        public final String passwordHash;
        public final String salt;
        public final long createdAt;

        public User(
                String nickname,
                String passwordHash,
                String salt,
                long createdAt
        ) {
            this.nickname = nickname;
            this.passwordHash = passwordHash;
            this.salt = salt;
            this.createdAt = createdAt;
        }
    }

    public UserManager() {
        usersFile = GameFiles.USERS.toPath();
        load();
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public String getCurrentNickname() {
        return currentUser == null ? null : currentUser.nickname;
    }

    public void logout() {
        currentUser = null;
    }

    // Returns null on success or an error message for the UI.
    public String login(String nickname, String password) {
        String name = nickname == null ? "" : nickname.trim();
        String pass = password == null ? "" : password;

        if (name.isEmpty()) {
            return "Введите никнейм";
        }
        if (pass.isEmpty()) {
            return "Введите пароль";
        }

        User user = users.get(normalizeNickname(name));
        if (user == null) {
            return "Пользователь не найден";
        }

        String hash = hashPassword(pass, user.salt);
        if (!MessageDigest.isEqual(
                hash.getBytes(StandardCharsets.UTF_8),
                user.passwordHash.getBytes(StandardCharsets.UTF_8)
        )) {
            return "Неверный пароль";
        }

        currentUser = user;
        Log.info("User logged in: " + user.nickname);
        return null;
    }

    // Returns null on success or an error message for the UI.
    public String register(String nickname, String password) {
        String name = nickname == null ? "" : nickname.trim();
        String pass = password == null ? "" : password;

        if (name.length() < MIN_NICKNAME_LENGTH
                || name.length() > MAX_NICKNAME_LENGTH) {
            return "Никнейм: от " + MIN_NICKNAME_LENGTH
                    + " до " + MAX_NICKNAME_LENGTH + " символов";
        }
        if (!name.matches(NICKNAME_PATTERN)) {
            return "Никнейм: только буквы, цифры, _ и -";
        }
        if (pass.length() < MIN_PASSWORD_LENGTH) {
            return "Пароль: минимум " + MIN_PASSWORD_LENGTH + " символа";
        }
        if (pass.length() > MAX_PASSWORD_LENGTH) {
            return "Пароль: максимум " + MAX_PASSWORD_LENGTH + " символов";
        }

        String key = normalizeNickname(name);
        if (users.containsKey(key)) {
            return "Пользователь уже существует";
        }

        String salt = generateSalt();
        String hash = hashPassword(pass, salt);
        User user = new User(name, hash, salt, System.currentTimeMillis());

        users.put(key, user);

        if (!save()) {
            users.remove(key);
            return "Не удалось сохранить пользователя";
        }

        currentUser = user;
        Log.info("User registered: " + user.nickname);
        return null;
    }

    private void load() {
        users.clear();

        if (!Files.isRegularFile(usersFile)) {
            return;
        }

        try {
            String text = Files.readString(usersFile, StandardCharsets.UTF_8);
            JsonValue document = new JsonReader().parse(text);

            if (document == null || !document.isObject()) {
                Log.warn("Users file is invalid");
                return;
            }

            JsonValue list = document.get("users");
            if (list == null || !list.isArray()) {
                return;
            }

            for (JsonValue entry = list.child; entry != null; entry = entry.next) {
                if (!entry.isObject()) {
                    continue;
                }

                String nickname = getString(entry, "nickname", "");
                String passwordHash = getString(entry, "passwordHash", "");
                String salt = getString(entry, "salt", "");
                long createdAt = getLong(entry, "createdAt", 0L);

                if (nickname.isEmpty() || passwordHash.isEmpty()) {
                    continue;
                }

                String key = normalizeNickname(nickname);
                if (users.containsKey(key)) {
                    continue;
                }

                users.put(key, new User(nickname, passwordHash, salt, createdAt));
            }

            Log.info("Loaded users: " + users.size());
        } catch (Exception e) {
            Log.errExc("Failed to load users: " + e.getMessage());
            users.clear();
        }
    }

    private boolean save() {
        try {
            JsonValue usersArray = array();

            for (User user : users.values()) {
                JsonValue entry = object();
                putString(entry, "nickname", user.nickname);
                putString(entry, "passwordHash", user.passwordHash);
                putString(entry, "salt", user.salt);
                putLong(entry, "createdAt", user.createdAt);
                usersArray.addChild(entry);
            }

            JsonValue document = object();
            putInt(document, "version", 1);
            document.addChild("users", usersArray);

            writeJson(usersFile, document);
            return true;
        } catch (Exception e) {
            Log.errExc("Failed to save users: " + e.getMessage());
            return false;
        }
    }

    private String generateSalt() {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return toHex(bytes);
    }

    private String hashPassword(String password, String salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String payload = salt + ":" + password;
            return toHex(digest.digest(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            builder.append(Character.forDigit((b >> 4) & 0xF, 16));
            builder.append(Character.forDigit(b & 0xF, 16));
        }
        return builder.toString();
    }

    private static String normalizeNickname(String nickname) {
        return nickname.trim().toLowerCase(Locale.ROOT);
    }

    private static void writeJson(Path path, JsonValue document) throws IOException {
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }

        StringWriter output = new StringWriter();
        document.prettyPrint(JsonWriter.OutputType.json, output);

        Path temporary = path.resolveSibling(path.getFileName() + ".tmp");
        Files.writeString(temporary, output.toString(), StandardCharsets.UTF_8);

        try {
            Files.move(
                    temporary,
                    path,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
            );
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(
                    temporary,
                    path,
                    StandardCopyOption.REPLACE_EXISTING
            );
        }
    }

    private static JsonValue object() {
        return new JsonValue(JsonValue.ValueType.object);
    }

    private static JsonValue array() {
        return new JsonValue(JsonValue.ValueType.array);
    }

    private static void putString(JsonValue object, String name, String value) {
        object.addChild(name, new JsonValue(value == null ? "" : value));
    }

    private static void putInt(JsonValue object, String name, int value) {
        object.addChild(name, new JsonValue((long) value));
    }

    private static void putLong(JsonValue object, String name, long value) {
        object.addChild(name, new JsonValue(value));
    }

    private static String getString(JsonValue object, String name, String defaultValue) {
        JsonValue value = object.get(name);
        return value == null || value.isNull() ? defaultValue : value.asString();
    }

    private static long getLong(JsonValue object, String name, long defaultValue) {
        JsonValue value = object.get(name);
        return value == null || !value.isNumber() ? defaultValue : value.asLong();
    }
}
