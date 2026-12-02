package labbook_connect.fhir;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.hl7.fhir.r4.model.CodeableConcept;
import org.hl7.fhir.r4.model.IdType;
import org.hl7.fhir.r4.model.Reference;
import org.hl7.fhir.r4.model.ServiceRequest;

import ca.uhn.fhir.rest.annotation.IdParam;
import ca.uhn.fhir.rest.annotation.Read;
import ca.uhn.fhir.rest.server.IResourceProvider;
import ca.uhn.fhir.rest.server.exceptions.InternalErrorException;
import ca.uhn.fhir.rest.server.exceptions.ResourceNotFoundException;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.json.JsonValue;

/**
 * Requested analysis of the FHIR facade, read side.
 *
 * The outside system knows a requested analysis by the reference it gave at
 * creation, and comes back to it to learn the number the laboratory gave to the
 * request. A calling system reads the first identifier of this resource and keeps
 * it as the accession number of its own order, so the record number comes first.
 * The logical id is that reference, not a LabBook id.
 **/
public class ServiceRequestResourceProvider implements IResourceProvider {

	private static final Logger logger = LoggerFactory.getLogger(ServiceRequestResourceProvider.class);

	private static final String SERVICE_ANALYSIS_REF = "/record/analysis/ref/";

	/** Identifier system of the record number given by the laboratory */
	private static final String SYSTEM_RECORD_NUMBER = "urn:labbook:record-number";

	/** Terminologies a requested analysis is named by */
	private static final String SYSTEM_LOINC         = "http://loinc.org";
	private static final String SYSTEM_ANALYSIS_CODE = "urn:labbook:analysis-code";

	/** Prefix making a system out of the short name LabBook keeps for a calling system */
	private static final String SYSTEM_EXTERNAL_PREFIX = "urn:labbook:external:";

	private final LabBookClient client;

	/**
	 * @param client Client of the LabBook API.
	 */
	public ServiceRequestResourceProvider(LabBookClient client) {
		this.client = client;
	}

	@Override
	public Class<ServiceRequest> getResourceType() {
		return ServiceRequest.class;
	}

	/**
	 * Reads one requested analysis by the reference the calling system gave at creation.
	 * @param theId Logical id, that reference.
	 * @return The requested analysis as a FHIR resource.
	 */
	@Read
	public ServiceRequest read(@IdParam IdType theId) {
		String reference = theId.getIdPart();

		/** A reference travels in a path, so anything that is not one is refused here */
		if (reference == null || !reference.matches("[A-Za-z0-9._-]{1,128}")) {
			throw new ResourceNotFoundException(theId);
		}

		String path = SERVICE_ANALYSIS_REF + client.externalSystem() + "/" + reference;

		LabBookClient.Answer answer = client.getFromLabBookWithStatus(path);

		switch (answer.status()) {
			case 200:
				break;
			case 404:
				throw new ResourceNotFoundException(theId);
			default:
				throw new InternalErrorException("LabBook answered HTTP " + answer.status() + " on " + path);
		}

		return toRequest(readObject(answer.body(), theId), reference);
	}

	/**
	 * Builds the requested analysis out of the record LabBook answered.
	 * @param row Record holding the analysis, with the analysis under "analysis".
	 * @param reference Reference the calling system gave, which is the logical id.
	 * @return The requested analysis.
	 */
	private ServiceRequest toRequest(JsonObject row, String reference) {
		ServiceRequest serviceRequest = new ServiceRequest();

		serviceRequest.setId(reference);

		/** First identifier, the one the calling system keeps as its accession number */
		String number = jsonField(row, "rec_num");

		if (!number.isEmpty()) {
			serviceRequest.addIdentifier().setSystem(SYSTEM_RECORD_NUMBER).setValue(number);
		}

		serviceRequest.addIdentifier()
				.setSystem(SYSTEM_EXTERNAL_PREFIX + client.externalSystem())
				.setValue(reference);

		serviceRequest.setStatus(statusOf(jsonField(row, "rec_status")));
		serviceRequest.setIntent(ServiceRequest.ServiceRequestIntent.ORDER);

		JsonObject analysis = row.getJsonObject("analysis");

		if (analysis != null) {
			serviceRequest.setCode(concept(jsonField(analysis, "ana_loinc"), jsonField(analysis, "ana_code"),
					jsonField(analysis, "ana_name")));
		}

		JsonObject patient = row.getJsonObject("patient");

		if (patient != null) {
			String reference_patient = patientReference(patient);

			if (!reference_patient.isEmpty()) {
				serviceRequest.setSubject(new Reference("Patient/" + reference_patient));
			}
		}

		logger.debug("Requested analysis {} of record {} read", reference, number);

		return serviceRequest;
	}

	/**
	 * Translates the status of the record into the status of the request. The
	 * laboratory has nothing left to do on a biologically validated record, every
	 * other status means the request is still live.
	 * @param status Status of the record, as a letter.
	 * @return The matching status.
	 */
	private ServiceRequest.ServiceRequestStatus statusOf(String status) {
		if ("B".equals(status)) {
			return ServiceRequest.ServiceRequestStatus.COMPLETED;
		}

		return ServiceRequest.ServiceRequestStatus.ACTIVE;
	}

	/**
	 * Builds the concept naming the analysis, with every terminology the laboratory holds.
	 * @param loinc LOINC code of the analysis, may be empty.
	 * @param code Code of the analysis in the laboratory, may be empty.
	 * @param label Name of the analysis, may be empty.
	 * @return The concept.
	 */
	private CodeableConcept concept(String loinc, String code, String label) {
		CodeableConcept concept = new CodeableConcept();

		if (!loinc.isEmpty()) {
			concept.addCoding().setSystem(SYSTEM_LOINC).setCode(loinc);
		}

		if (!code.isEmpty()) {
			concept.addCoding().setSystem(SYSTEM_ANALYSIS_CODE).setCode(code);
		}

		if (!label.isEmpty()) {
			concept.setText(label);
		}

		return concept;
	}

	/**
	 * Returns the patient reference to put on the request. The calling system only
	 * answers to the id of its own Patient resource, so that one comes first, and
	 * the LabBook code is the fallback.
	 * @param patient Patient block of the record.
	 * @return The reference, empty when the record carries none.
	 */
	private String patientReference(JsonObject patient) {
		for (JsonObject reference : jsonArray(patient, "pat_resource")) {
			String ref = jsonField(reference, "ref");

			if (!ref.isEmpty()) {
				return ref;
			}
		}

		return jsonField(patient, "pat_code");
	}

	/**
	 * Reads the answer of LabBook as one object.
	 * @param answer Body LabBook answered.
	 * @param theId Id asked for, named in the refusal.
	 * @return The object.
	 */
	private JsonObject readObject(String answer, IdType theId) {
		try (JsonReader reader = Json.createReader(new StringReader(answer))) {
			JsonValue value = reader.readValue();

			/** LabBook answers null or an empty body when it found nothing */
			if (value.getValueType() != JsonValue.ValueType.OBJECT) {
				throw new ResourceNotFoundException(theId);
			}

			return value.asJsonObject();
		}
	}

	/**
	 * Reads an array of objects, empty when absent.
	 * @param row Object holding the array.
	 * @param field Name of the array.
	 * @return Its objects.
	 */
	private List<JsonObject> jsonArray(JsonObject row, String field) {
		JsonValue value = row.get(field);

		if (value == null || value.getValueType() != JsonValue.ValueType.ARRAY) {
			return new ArrayList<>();
		}

		return new ArrayList<>(value.asJsonArray().getValuesAs(JsonObject.class));
	}

	/**
	 * Reads a field as text, empty when absent or null.
	 * @param row Object holding the field.
	 * @param field Name of the field.
	 * @return Its value.
	 */
	private String jsonField(JsonObject row, String field) {
		JsonValue value = row.get(field);

		if (value == null || value.getValueType() == JsonValue.ValueType.NULL) {
			return "";
		}

		if (value.getValueType() == JsonValue.ValueType.STRING) {
			return row.getString(field, "");
		}

		return value.toString();
	}
}
