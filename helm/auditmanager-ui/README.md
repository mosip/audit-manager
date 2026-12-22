# Audit Manager UI

Helm chart for installing the Audit Manager dashboard (nginx + Angular).

## Install

```console
$ kubectl create namespace kernel
$ helm repo add mosip https://mosip.github.io
$ helm -n kernel install my-release mosip/auditmanager-ui --set audit.apiHost=<api-internal-host>
```
