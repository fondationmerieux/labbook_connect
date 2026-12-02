# Installing the labonfhir module on OpenMRS

OpenMRS Reference Application 3.7.1, running in podman containers.

OpenMRS answers in FHIR but cannot call another system on its own. The `labonfhir` module adds what is missing: when a
lab order is created, it builds a FHIR message and posts it to the laboratory address.

## 1. Connect and check the prerequisites

```
ssh root@openmrs
podman ps
podman exec openmrs-distro-referenceapplication_backend_1 ls /openmrs/data/modules
```

The list must contain `event`, `fhir2`, `webservices.rest` and `legacyui`. That same directory is where the new module
is dropped.

## 2. Download the module and rename it

```
cd /tmp
curl -LO https://mavenrepo.openmrs.org/public/org/openmrs/module/labonfhir-omod/1.5.3/labonfhir-omod-1.5.3.jar
mv labonfhir-omod-1.5.3.jar labonfhir-1.5.3.omod
```

The OpenMRS repository publishes this module as a `.jar` only, while OpenMRS loads `.omod` files only. Same file, the
name alone changes.

## 3. Drop the module and restart

```
podman cp labonfhir-1.5.3.omod openmrs-distro-referenceapplication_backend_1:/openmrs/data/modules/
podman restart openmrs-distro-referenceapplication_backend_1
podman restart openmrs-distro-referenceapplication_gateway_1
```

Restarting the gateway is not optional. Without it the interface answers Bad Gateway, because nginx resolved the backend
address once at its own startup and that address changes on every container restart.

## 4. Check that the module is loaded

Legacy interface, `http://openmrs:8081/openmrs/index.htm`, Administration, Scheduler, Manage Scheduler. The module shows
up as two tasks, `OpenELIS Pull Task` and `Retry Failed Tasks`.

Stop `OpenELIS Pull Task` for as long as the laboratory facade is not in service, otherwise it polls the laboratory
every 30 seconds and fills the log with 404 errors.

## 5. Settings

The module has no page of its own in the administration menu. Its properties are set in Administration, Maintenance,
Advanced Settings, searching for `labonfhir`. Five of them have to be filled in.

| Property | Default value | What it does |
|---|---|---|
| `labonfhir.lisUrl` | `http://localhost:8080/fhir/` | Laboratory address, to be replaced by the address of the LabBook Connect facade, `https://<name of the LabBook machine>/connect/fhir/` |
| `labonfhir.authType` | `Basic` | Authentication method for the calls to the laboratory |
| `labonfhir.username` | `user` | Account used for those calls |
| `labonfhir.password` | empty | Password of that account |
| `labonfhir.filterDemoData` | `true` | Leaves out the patients of the demonstration data set. Has to be set to `false` on a test or demonstration instance, which holds those patients only, otherwise nothing is ever sent and no error shows up |

The fourteen remaining properties stay at their default value, and sending is already switched on (`activateFhirPush`).
`labUpdateTriggerObject` says when the module sends. Leave it at `Encounter`: the module then waits for the consultation
to be saved and sends the tests it carries, which gives one LabBook file per consultation. Set to `Order`, it would
react to each test ordered, while a consultation holding two tests has to give a single file.

Left at `true`, `filterDemoData` makes an order created in OpenMRS leave no trace anywhere, neither a task on its side
nor a call on the facade side, and no error message. Set to `false`, the same order reaches LabBook two seconds later.

Once those five values are in place, restart `OpenELIS Pull Task`.

## 6. Certificate, when the facade is in `https`

OpenMRS turns down a call to an `https` address whose certificate it does not know, and the refusal shows up in its log
only. The certificate of the LabBook machine has to be added to the Java trust store, inside the backend container.

```
openssl s_client -connect <name of the LabBook machine>:443 -showcerts </dev/null 2>/dev/null \
        | openssl x509 > /tmp/labbook.crt
podman cp /tmp/labbook.crt openmrs-distro-referenceapplication_backend_1:/tmp/
podman exec openmrs-distro-referenceapplication_backend_1 \
        keytool -importcert -cacerts -storepass changeit -noprompt \
        -alias <name of the LabBook machine> -file /tmp/labbook.crt
podman restart openmrs-distro-referenceapplication_backend_1
podman restart openmrs-distro-referenceapplication_gateway_1
```

A self-signed certificate does the job, no authority is needed.

To check that it is in place:

```
podman exec openmrs-distro-referenceapplication_backend_1 \
        keytool -list -cacerts -storepass changeit -alias <name of the LabBook machine>
```

That store sits in the container and not on the machine. It survives a restart of the container and a reboot of the
machine, but not the destruction of the container: a `podman rm`, a `down` of the composition or a new version of the
OpenMRS image gives back a container built from the image, without the certificate.
