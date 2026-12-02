Instance:    LabBookResultExample
InstanceOf:  LabBookResult
Usage:       #example
Title:       "Result, as the facade publishes it"
Description: "One validated result of an amylase, with the reference range of the laboratory. Names and values are made up."

* status = #final
* code.coding[loinc].system = "http://loinc.org"
* code.coding[loinc].code = #1798-8
* code.coding[labbookCode].system = "urn:labbook:variable-code"
* code.coding[labbookCode].code = #67
* code.text = "Amylase"
* subject = Reference(LabBookPatientExample)
* effectiveDateTime = "2026-11-10T16:20:00+01:00"
* valueQuantity.value = 69
* valueQuantity.unit = "UI/l"
* interpretation.coding[0].system = "http://terminology.hl7.org/CodeSystem/v3-ObservationInterpretation"
* interpretation.coding[0].code = #N
* referenceRange.low.value = 18
* referenceRange.low.unit = "UI/l"
* referenceRange.high.value = 102
* referenceRange.high.unit = "UI/l"


Instance:    LabBookReportExample
InstanceOf:  LabBookReport
Usage:       #example
Title:       "Report, as the facade publishes it"
Description: "The report of one analysis, naming the result above. Its id holds the record and the analysis it answers."

* id = "312-675"
* status = #final
* code.coding[loinc].system = "http://loinc.org"
* code.coding[loinc].code = #1798-8
* code.coding[labbookCode].system = "urn:labbook:analysis-code"
* code.coding[labbookCode].code = #B049
* code.text = "Amylase"
* subject = Reference(LabBookPatientExample)
* issued = "2026-11-10T16:20:00+01:00"
* result[0] = Reference(LabBookResultExample)
