package labbook_connect.fhir;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The mapping of every declared caller.
 *
 * Each software that calls the facade has its own reference data, so it has its
 * own file and its own mapping, all read at startup and read again on demand. A
 * request is then served with the one of the caller it comes from.
 **/
public class Mappings {

	private static final Logger logger = LoggerFactory.getLogger(Mappings.class);

	/** One mapping per caller, by its short name, replaced by a reload while requests read it */
	private final Map<String, Mapping> mappings = new ConcurrentHashMap<>();

	/** Short names of the declared callers, a new one needing connect.toml to be read again */
	private final List<String> names;

	/** Served to a request that has no caller, and which translates nothing */
	private final Mapping none = new Mapping("");

	/**
	 * Reads the mapping of every declared caller.
	 * @param names Short names of those callers.
	 */
	public Mappings(List<String> names) {
		this.names = names;
		read();
	}

	/**
	 * Reads the mapping of every declared caller again, so that a file dropped from LabBook is
	 * taken into account without restarting Connect.
	 * @return Number of callers whose mapping was read.
	 */
	public int reload() {
		logger.info("Mapping of every caller read again");
		return read();
	}

	/**
	 * Reads the file of every caller, replacing what was read before.
	 * @return Number of callers read.
	 */
	private int read() {
		for (String name : names) {
			mappings.put(name, new Mapping(name));
		}

		return names.size();
	}

	/**
	 * Returns the mapping of the caller of the request being answered.
	 * @return It, or one that translates nothing.
	 */
	public Mapping current() {
		return mappings.getOrDefault(AuthenticationInterceptor.current(), none);
	}
}
