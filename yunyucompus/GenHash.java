import org.springframework.security.crypto.bcrypt.BCrypt;

public class GenHash {
    public static void main(String[] args) {
        for (String raw : args) {
            System.out.println(raw + " => " + BCrypt.hashpw(raw, BCrypt.gensalt(10)));
        }
    }
}
