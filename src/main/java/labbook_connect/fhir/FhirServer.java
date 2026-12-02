package labbook_connect.fhir;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ca.uhn.fhir.context.FhirContext;
import ca.uhn.fhir.rest.server.RestfulServer;
import ca.uhn.fhir.rest.server.interceptor.ResponseHighlighterInterceptor;
import jakarta.servlet.ServletException;
import labbook_connect.labbook_connect.App;

/**
 * FHIR R4 facade of LabBook Connect.
 *
 * HAPI RestfulServer in Plain Server mode: no database of its own, every
 * resource is built from the LabBook API. Mounted on /connect/fhir, it
 * answers /connect/fhir/metadata with its CapabilityStatement.
 **/
public class FhirServer extends RestfulServer {

	private static final long serialVersionUID = 1L;

	private static final Logger logger = LoggerFactory.getLogger(FhirServer.class);

	/** Client of the LabBook API, the same one the management screen questions */
	private final transient LabBookClient client;

	/**
	 * @param client Client of the LabBook API the resource providers call.
	 */
	public FhirServer(LabBookClient client) {
		this.client = client;
	}

	/**
	 * Sets up the FHIR context, the server identity and the resource providers.
	 */
	@Override
	protected void initialize() throws ServletException {
		setFhirContext(FhirContext.forR4());

		setServerName("LabBook Connect FHIR facade");
		setServerVersion(App.VERSION);

		/** Who may call, read once, and the mapping of each one, which a reload reads again */
		Callers  callers  = new Callers();
		Mappings mappings = new Mappings(callers.names());

		App.fhir_mappings = mappings;

		/** One resource provider per FHIR resource, all sharing the same client */
		PatientResourceProvider patient = new PatientResourceProvider(client);

		registerProvider(patient);
		registerProvider(new RecordTransactionProvider(client, mappings));
		registerProvider(new TaskResourceProvider(client));
		registerProvider(new ServiceRequestResourceProvider(client));
		registerProvider(new DiagnosticReportResourceProvider(client, patient, mappings));

		/** Who calls is checked first, so a stranger never reaches a resource provider */
		registerInterceptor(new AuthenticationInterceptor(callers));

		/** Every request received, refused ones included, goes to the log */
		registerInterceptor(new RequestLogInterceptor());

		/** Readable answers when the facade is called from a browser */
		registerInterceptor(new ResponseHighlighterInterceptor());

		setDefaultPrettyPrint(true);

		logger.info("FHIR facade initialized, R4, server version {}", App.VERSION);
	}
}
