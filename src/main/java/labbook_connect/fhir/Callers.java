package labbook_connect.fhir;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.moandjiezana.toml.Toml;

import labbook_connect.labbook_connect.App;

/**
 * Software allowed to call the FHIR facade.
 *
 * Every request carries the name and the password of a caller, and the facade
 * answers nothing before it has recognised them. The settings file holds one
 * block per caller, with the password as a SHA-256 digest, so that reading the
 * file does not give the password away.
 *
 * Declaring no caller closes the facade: it then answers nothing but a refusal,
 * because a facade that hands out patient data to whoever asks is worse than a
 * facade that is off.
 **/
public class Callers {

	private static final Logger logger = LoggerFactory.getLogger(Callers.class);

	/** One declared caller */
	private record Caller(String name, String user, String digest) { }

	private final List<Caller> callers = new ArrayList<>();

	/**
	 * Reads the callers of the settings file.
	 */
	public Callers() {
		File file = new File(App.SETTING_FILE);

		if (!file.exists()) {
			logger.error("No settings file, the FHIR facade refuses every request");
			return;
		}

		try {
			load(new Toml().read(file).toMap());
		} catch (RuntimeException unreadable) {
			logger.error("Callers unreadable in {}, the FHIR facade refuses every request: {}",
					App.SETTING_FILE, unreadable.getMessage());
			return;
		}

		if (callers.isEmpty()) {
			logger.error("No caller declared in {}, the FHIR facade refuses every request."
					+ " Add a [[caller]] block to open it", App.SETTING_FILE);
			return;
		}

		StringBuilder names = new StringBuilder();

		for (Caller caller : callers) {
			names.append(names.length() > 0 ? ", " : "").append(caller.name());
		}

		logger.info("FHIR facade open to {} declared caller(s): {}", callers.size(), names);
	}

	/**
	 * Returns the names of the declared callers, so each one gets its own mapping.
	 * @return Those names, empty when none is declared.
	 */
	public List<String> names() {
		List<String> names = new ArrayList<>();

		for (Caller caller : callers) {
			names.add(caller.name());
		}

		return names;
	}

	/**
	 * Returns the caller this user and password belong to.
	 * @param user Name sent by the caller.
	 * @param password Password sent by the caller.
	 * @return Its short name, or empty when no caller matches.
	 */
	public String nameOf(String user, String password) {
		if (user == null || password == null) {
			return "";
		}

		String digest = digestOf(password);

		if (digest.isEmpty()) {
			return "";
		}

		for (Caller caller : callers) {
			/** Both have to match, and the digest is compared without regard to case */
			if (caller.user().equals(user) && caller.digest().equalsIgnoreCase(digest)) {
				return caller.name();
			}
		}

		return "";
	}

	/**
	 * Returns the SHA-256 digest of one password, written as the command
	 * "echo -n <password> | sha256sum" writes it.
	 * @param password Password to digest.
	 * @return Its digest in lower case, empty when it cannot be computed.
	 */
	private String digestOf(String password) {
		try {
			byte[] bytes = MessageDigest.getInstance("SHA-256")
					.digest(password.getBytes(StandardCharsets.UTF_8));

			StringBuilder digest = new StringBuilder(bytes.length * 2);

			for (byte one : bytes) {
				digest.append(String.format("%02x", one));
			}

			return digest.toString();
		} catch (NoSuchAlgorithmException never) {
			logger.error("SHA-256 is missing from this Java, callers cannot be checked");
			return "";
		}
	}

	/**
	 * Fills the list out of the settings file.
	 * @param root The file, as a map.
	 */
	@SuppressWarnings("unchecked")
	private void load(Map<String, Object> root) {
		Object found = root.get("caller");

		if (!(found instanceof List)) {
			return;
		}

		for (Object one : (List<Object>) found) {
			if (!(one instanceof Map)) {
				continue;
			}

			Map<String, Object> block = (Map<String, Object>) one;

			String name   = text(block, "name");
			String user   = text(block, "user");
			String digest = text(block, "password_sha256");

			if (name.isEmpty() || user.isEmpty() || digest.isEmpty()) {
				logger.error("A [[caller]] block of {} is missing its name, user or password_sha256,"
						+ " it is left out", App.SETTING_FILE);
				continue;
			}

			callers.add(new Caller(name, user, digest));
		}
	}

	/**
	 * Reads one field as text, empty when absent.
	 * @param block Block holding it.
	 * @param key Name of the field.
	 * @return Its value, trimmed.
	 */
	private String text(Map<String, Object> block, String key) {
		Object found = block.get(key);

		return found instanceof String ? ((String) found).trim() : "";
	}
}
