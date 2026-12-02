Profile:     LabBookResult
Parent:      Observation
Id:          labbook-result
Title:       "Result"
Description: "One validated result. A result the laboratory measured comes as a number with its unit, anything else comes as the text the laboratory wrote."

* status 1..1 MS
* status = #final (exactly)

* code 1..1 MS
* code.coding ^slicing.discriminator.type = #value
* code.coding ^slicing.discriminator.path = "system"
* code.coding ^slicing.rules = #open
* code.coding ^slicing.description = "One coding per terminology the laboratory holds"
* code.coding contains
    loinc 0..1 MS and
    labbookCode 0..1 MS
* code.coding[loinc].system = "http://loinc.org" (exactly)
* code.coding[loinc] ^short = "LOINC code of the result variable, the one the calling system matches"
* code.coding[labbookCode].system = "urn:labbook:variable-code" (exactly)
* code.coding[labbookCode] ^short = "Code of the result variable in the laboratory"

* subject 1..1 MS
* subject ^short = "The patient, the same reference as the report"

* effective[x] only dateTime
* effective[x] MS
* effective[x] ^short = "When this result was biologically validated"

* value[x] only Quantity or string
* value[x] MS
* value[x] ^short = "A number with its unit, or the text the laboratory wrote"

* interpretation 0..1 MS
* interpretation ^short = "L, H or N, worked out by the laboratory from its own reference range"

* referenceRange 0..1 MS
* referenceRange ^short = "Reference range of this laboratory, absent when it holds none"
* referenceRange.low ^short = "Lower bound, in the unit of the value"
* referenceRange.high ^short = "Upper bound, in the unit of the value"

// LabBook holds no equivalent, so the facade never sends these
* bodySite 0..0
* method 0..0
* specimen 0..0
* device 0..0
* component 0..0
