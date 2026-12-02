package labbook_connect.fhir;

import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.moandjiezana.toml.Toml;

import labbook_connect.labbook_connect.App;

/**
 * Mapping between the reference data of the laboratory and that of one
 * calling system.
 *
 * The LOINC code carries the exchange, but it does not carry everything: it is
 * missing on some analyses, it sometimes differs on both sides, it does not code
 * the values of a coded result, and the units may differ by more than their
 * spelling. What differs is declared in a file of its own per calling system,
 * mapping_<name>.toml beside connect.toml, read once at startup. Without that
 * file nothing is translated, which is the behaviour of every version before
 * this one.
 *
 * The file follows the LIVD shape already used for the analyzers, so that a
 * laboratory reads one format and not two: ivd_test for the analyses, ivd_mapping
 * for the result variables, their units and their coded values.
 **/
public class Mapping {

	private static final Logger logger = LoggerFactory.getLogger(Mapping.class);

	/** Multiplies the value of the laboratory, divides it, or leaves it alone */
	private static final String CONVERT_MUL = "mul";
	private static final String CONVERT_DIV = "div";

	/** One declared result variable, with its unit and its coded values */
	private static class Rule {
		private String vendorResult = "";
		private String lisResult    = "";
		private String lisTest      = "";
		private String vendorUnit   = "";
		private String convert      = "";
		private BigDecimal factor   = BigDecimal.ZERO;
		private int decimals        = -1;
		private final Map<String, String> values = new HashMap<>();
	}

	/** Name of the calling system, which names the file */
	private final String system;

	/** Analyses, read both ways */
	private final Map<String, String> analysisToVendor = new HashMap<>();
	private final Map<String, String> vendorToAnalysis = new HashMap<>();

	/** Result variables, in the order of the file */
	private final List<Rule> rules = new ArrayList<>();

	/** Whether a file was found and read */
	private boolean read = false;

	/** Results left out, by the analysis that holds them */
	private final Map<String, Set<String>> excluded = new HashMap<>();

	/**
	 * Reads the mapping of one calling system.
	 * @param system Name of that system, the one of external.system_name.
	 */
	public Mapping(String system) {
		this.system = system == null ? "" : system.trim();

		if (this.system.isEmpty()) {
			return;
		}

		File source = sourceOf();

		if (source == null) {
			return;
		}

		try {
			load(new Toml().read(source).toMap());

			read = true;

			logger.info("Mapping of {} read from {}, {} analyses, {} result variables and {}"
					+ " analyses holding results left out", this.system, source.getPath(),
					analysisToVendor.size(), rules.size(), excluded.size());
		} catch (RuntimeException unreadable) {
			logger.error("Mapping of {} unreadable in {}, nothing is translated: {}",
					this.system, source.getPath(), unreadable.getMessage());
		}
	}

	/**
	 * Tells whether one result is left out of what is sent to the calling system.
	 *
	 * A laboratory fills every result of an analysis, and the calling system holds only some
	 * of them. Sent a result it does not know, it refuses it, and the results it would have
	 * taken are lost with it. So the ones it does not hold are named in exclude_result, on the
	 * ivd_test of their analysis.
	 *
	 * @param analysis Code of the analysis in the laboratory.
	 * @param variable Code of the result in the laboratory.
	 * @return True when that result must not be sent.
	 */
	public boolean excluded(String analysis, String variable) {
		Set<String> results = excluded.get(trimmed(analysis));

		return results != null && results.contains(trimmed(variable));
	}

	/**
	 * Returns the code the calling system gives to one analysis.
	 * @param analysis Code of the analysis in the laboratory.
	 * @return That code, or empty when the file declares none.
	 */
	public String analysisCode(String analysis) {
		return analysisToVendor.getOrDefault(trimmed(analysis), "");
	}

	/**
	 * Returns the analysis of the laboratory whose code, for the calling system, is the
	 * one given, so a request arriving with their code finds our analysis.
	 * @param code Code of the analysis for the calling system.
	 * @return Code of that analysis in the laboratory, or empty.
	 */
	public String analysisOf(String code) {
		return vendorToAnalysis.getOrDefault(trimmed(code), "");
	}

	/**
	 * Returns the code the calling system gives to one result variable.
	 * @param analysis Code of the analysis in the laboratory.
	 * @param variable Code of the variable in the laboratory.
	 * @return That code, or empty when the file declares none.
	 */
	public String variableCode(String analysis, String variable) {
		Rule rule = ruleOf(analysis, variable);

		return rule == null ? "" : rule.vendorResult;
	}

	/**
	 * Returns the identifier the calling system gives to one value of a coded result.
	 * @param analysis Code of the analysis in the laboratory.
	 * @param variable Code of the variable in the laboratory.
	 * @param value Value as the laboratory wrote it.
	 * @return That identifier, or empty when the file declares none.
	 */
	public String valueCode(String analysis, String variable, String value) {
		Rule rule = ruleOf(analysis, variable);

		if (rule == null) {
			return "";
		}

		return rule.values.getOrDefault(trimmed(value), "");
	}

	/**
	 * Returns the unit the calling system expects for one result variable, which is the
	 * unit the converted value is given in.
	 * @param analysis Code of the analysis in the laboratory.
	 * @param variable Code of the variable in the laboratory.
	 * @return That unit, or empty when the file declares none.
	 */
	public String unit(String analysis, String variable) {
		Rule rule = ruleOf(analysis, variable);

		return rule == null ? "" : rule.vendorUnit;
	}

	/**
	 * Converts one measured value into the unit of the calling system.
	 *
	 * A unit that differs by more than its spelling makes a result unreadable on the
	 * other side, and nothing there says so, since it keeps the unit of its own
	 * reference data. The file states the operation to apply, and without it the
	 * value travels as the laboratory measured it.
	 *
	 * @param analysis Code of the analysis in the laboratory.
	 * @param variable Code of the variable in the laboratory.
	 * @param value Value of the laboratory, a number.
	 * @return The converted value, or the one given when nothing is declared.
	 */
	public BigDecimal convert(String analysis, String variable, BigDecimal value) {
		Rule rule = ruleOf(analysis, variable);

		if (rule == null || value == null || rule.factor.signum() == 0) {
			return value;
		}

		if (CONVERT_MUL.equalsIgnoreCase(rule.convert)) {
			return value.multiply(rule.factor);
		}

		if (CONVERT_DIV.equalsIgnoreCase(rule.convert)) {
			return value.divide(rule.factor, 6, java.math.RoundingMode.HALF_UP).stripTrailingZeros();
		}

		return value;
	}

	/**
	 * Tells whether a mapping was read, which the log of an untranslated value needs.
	 * @return true when the file exists and could be read.
	 */
	public boolean exists() {
		return read;
	}

	/**
	 * Returns the file holding the mapping of this calling system.
	 *
	 * The name may carry what comes after it, so that a file shipped for one language of the
	 * reference data works without being renamed. Several such files at once is a mistake we
	 * refuse rather than pick one of them.
	 *
	 * @return That file, or null when there is none or more than one.
	 */
	private File sourceOf() {
		File directory = new File(App.STORAGE_ROOT);
		String prefix  = "mapping_" + system;

		File[] found = directory.listFiles((unused, name) ->
				name.startsWith(prefix) && name.endsWith(".toml"));

		if (found == null || found.length == 0) {
			logger.info("No mapping file for {} in {}, codes of the laboratory are sent as"
					+ " they are", system, App.STORAGE_ROOT);
			return null;
		}

		if (found.length > 1) {
			StringBuilder names = new StringBuilder();

			for (File one : found) {
				names.append(names.length() > 0 ? ", " : "").append(one.getName());
			}

			logger.error("Several mapping files for {} in {} ({}), nothing is translated."
					+ " Keep only the one of the language of the reference data", system,
					App.STORAGE_ROOT, names);
			return null;
		}

		return found[0];
	}

	/**
	 * Rounds one measured value as the calling system accepts it.
	 *
	 * A calling system may refuse a decimal on a result it holds as a whole number, and it
	 * refuses it on its side, where the laboratory never sees it. The file states how many
	 * decimals it keeps, and without that line the value travels as the laboratory wrote it.
	 *
	 * @param analysis Code of the analysis in the laboratory.
	 * @param variable Code of the variable in the laboratory.
	 * @param value Value already converted into the unit of the calling system.
	 * @return The rounded value, or the one given when nothing is declared.
	 */
	public BigDecimal round(String analysis, String variable, BigDecimal value) {
		Rule rule = ruleOf(analysis, variable);

		if (rule == null || value == null || rule.decimals < 0) {
			return value;
		}

		return value.setScale(rule.decimals, java.math.RoundingMode.HALF_UP);
	}

	/**
	 * Reads the number of decimals declared for one result variable.
	 * @param mapped Section of that variable.
	 * @return That number, or -1 when the line is absent.
	 */
	private int decimals(Map<String, Object> mapped) {
		Object found = mapped == null ? null : mapped.get("decimals");

		if (found instanceof Number) {
			return ((Number) found).intValue();
		}

		if (found instanceof String) {
			try {
				return Integer.parseInt(((String) found).trim());
			} catch (NumberFormatException notANumber) {
				return -1;
			}
		}

		return -1;
	}

	/**
	 * Returns one list of words of the file.
	 * @param table The block holding it.
	 * @param key Name of the list.
	 * @return Its words, without the empty ones, or an empty list.
	 */
	@SuppressWarnings("unchecked")
	private List<String> texts(Map<String, Object> table, String key) {
		List<String> words = new ArrayList<>();
		Object value = table == null ? null : table.get(key);

		if (!(value instanceof List)) {
			return words;
		}

		for (Object one : (List<Object>) value) {
			if (one != null && !one.toString().trim().isEmpty()) {
				words.add(one.toString());
			}
		}

		return words;
	}

	/**
	 * Fills the mapping out of the file.
	 * @param root The file, as a map.
	 */
	private void load(Map<String, Object> root) {
		for (Map<String, Object> test : tables(root, "ivd_test")) {
			String lis    = text(test, "lis_test_code");
			String vendor = text(test, "vendor_test_code");

			if (lis.isEmpty() || vendor.isEmpty()) {
				continue;
			}

			analysisToVendor.put(lis, vendor);
			vendorToAnalysis.put(vendor, lis);

			Set<String> left = new HashSet<>();

			for (String result : texts(test, "exclude_result")) {
				left.add(trimmed(result));
			}

			if (!left.isEmpty()) {
				excluded.put(lis, left);
			}
		}

		for (Map<String, Object> mapped : tables(root, "ivd_mapping")) {
			Rule rule = new Rule();

			rule.vendorResult = text(mapped, "vendor_result_code");
			rule.lisResult    = text(mapped, "lis_result_code");
			rule.lisTest      = text(mapped, "lis_test_code");
			rule.vendorUnit   = text(mapped, "vendor_unit");
			rule.convert      = text(mapped, "convert");
			rule.factor       = number(mapped, "factor");
			rule.decimals     = decimals(mapped);

			for (Map<String, Object> value : tables(mapped, "value")) {
				String lis    = text(value, "lis_value");
				String vendor = text(value, "vendor_value");

				if (!lis.isEmpty() && !vendor.isEmpty()) {
					rule.values.put(lis, vendor);
				}
			}

			if (!rule.lisResult.isEmpty()) {
				rules.add(rule);
			}
		}
	}

	/**
	 * Returns the rule of one result variable, the one restricted to this analysis
	 * first, the one that holds for every analysis otherwise.
	 * @param analysis Code of the analysis in the laboratory.
	 * @param variable Code of the variable in the laboratory.
	 * @return That rule, or null.
	 */
	private Rule ruleOf(String analysis, String variable) {
		String wantedAnalysis = trimmed(analysis);
		String wantedVariable = trimmed(variable);

		if (wantedVariable.isEmpty()) {
			return null;
		}

		Rule general = null;

		for (Rule rule : rules) {
			if (!rule.lisResult.equals(wantedVariable)) {
				continue;
			}

			if (rule.lisTest.equals(wantedAnalysis)) {
				return rule;
			}

			if (rule.lisTest.isEmpty() && general == null) {
				general = rule;
			}
		}

		return general;
	}

	/**
	 * Reads an array of tables, empty when absent.
	 * @param level Level holding it.
	 * @param key Name of the array.
	 * @return Its tables.
	 */
	@SuppressWarnings("unchecked")
	private List<Map<String, Object>> tables(Map<String, Object> level, String key) {
		Object found = level == null ? null : level.get(key);

		if (!(found instanceof List)) {
			return new ArrayList<>();
		}

		List<Map<String, Object>> kept = new ArrayList<>();

		for (Object one : (List<Object>) found) {
			if (one instanceof Map) {
				kept.add((Map<String, Object>) one);
			}
		}

		return kept;
	}

	/**
	 * Reads one field as text, empty when absent.
	 * @param level Level holding it.
	 * @param key Name of the field.
	 * @return Its value, trimmed.
	 */
	private String text(Map<String, Object> level, String key) {
		Object found = level == null ? null : level.get(key);

		return found instanceof String ? ((String) found).trim() : "";
	}

	/**
	 * Reads one field as a number, zero when absent or unreadable.
	 * @param level Level holding it.
	 * @param key Name of the field.
	 * @return Its value.
	 */
	private BigDecimal number(Map<String, Object> level, String key) {
		Object found = level == null ? null : level.get(key);

		if (found instanceof Number) {
			return new BigDecimal(found.toString());
		}

		if (found instanceof String) {
			try {
				return new BigDecimal(((String) found).trim());
			} catch (NumberFormatException notANumber) {
				return BigDecimal.ZERO;
			}
		}

		return BigDecimal.ZERO;
	}

	/**
	 * Returns one code without its spaces, empty when absent.
	 * @param code Code to clean.
	 * @return It, trimmed.
	 */
	private String trimmed(String code) {
		return code == null ? "" : code.trim();
	}
}
