package labbook_connect.fhir;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ca.uhn.fhir.interceptor.api.Hook;
import ca.uhn.fhir.interceptor.api.Interceptor;
import ca.uhn.fhir.interceptor.api.Pointcut;
import ca.uhn.fhir.rest.server.exceptions.AuthenticationException;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Checks who calls the FHIR facade, before anything else happens.
 *
 * The facade hands out patient data and creates records, so a caller it does not
 * recognise is refused with a 401 and never reaches a resource provider. The
 * check runs on the earliest point of the chain, so a refusal costs nothing and
 * leaves no trace of the data asked for.
 *
 * Basic is the method used, because the module of the calling system knows only
 * that one and client certificates. It carries the password on every call, so it
 * is only worth something over HTTPS, and that is said in the log at startup.
 **/
@Interceptor
public class AuthenticationInterceptor {

	private static final Logger logger = LoggerFactory.getLogger(AuthenticationInterceptor.class);

	/** What the caller sends, and what we answer when it is not enough */
	private static final String BASIC = "Basic ";
	private static final String REALM = "LabBook Connect";

	/** Name of the caller recognised, read by the rest of the chain of this request */
	private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

	private final Callers callers;

	/**
	 * @param callers Callers declared in the settings file.
	 */
	public AuthenticationInterceptor(Callers callers) {
		this.callers = callers;
	}

	/**
	 * Refuses a request whose caller is unknown.
	 * @param request Request as the servlet container received it.
	 */
	@Hook(Pointcut.SERVER_INCOMING_REQUEST_PRE_PROCESSED)
	public void incoming(HttpServletRequest request) {
		String header = request.getHeader("Authorization");

		if (header == null || !header.startsWith(BASIC)) {
			refuse(request, "no Basic Authorization header");
		}

		String decoded;

		try {
			decoded = new String(Base64.getDecoder().decode(header.substring(BASIC.length()).trim()),
					StandardCharsets.UTF_8);
		} catch (IllegalArgumentException unreadable) {
			refuse(request, "unreadable Authorization header");
			return;
		}

		int colon = decoded.indexOf(':');

		if (colon < 0) {
			refuse(request, "Authorization header without a password");
			return;
		}

		String user = decoded.substring(0, colon);
		String name = callers.nameOf(user, decoded.substring(colon + 1));

		if (name.isEmpty()) {
			refuse(request, "user " + user + " is not a declared caller, or its password is wrong");
			return;
		}

		CURRENT.set(name);
	}

	/**
	 * Returns the caller of the request being answered, so the rest of the facade
	 * knows which software it talks to, its mapping file and the name LabBook
	 * keeps with the record.
	 * @return Its short name, empty outside a request.
	 */
	public static String current() {
		String name = CURRENT.get();

		return name == null ? "" : name;
	}

	/**
	 * Forgets the caller once the answer is sent, so the next request on this thread
	 * never inherits it.
	 */
	@Hook(Pointcut.SERVER_PROCESSING_COMPLETED)
	public void answered() {
		CURRENT.remove();
	}

	/**
	 * Refuses the request, says why in the log, and asks for a password.
	 * @param request Request being refused.
	 * @param why Reason, for the log only. The caller is told nothing of it.
	 */
	private void refuse(HttpServletRequest request, String why) {
		logger.warn("Request refused from {}, {} {}: {}", request.getRemoteAddr(),
				request.getMethod(), request.getRequestURI(), why);

		throw new AuthenticationException("Authentication required")
				.addAuthenticateHeaderForRealm(REALM);
	}
}
