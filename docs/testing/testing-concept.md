# Testkonzept

## Teststrategie

Alle öffentlich zugänglichen Methoden werden, soweit möglich, mittels Unit-Tests auf ihre korrekte Funktionalität
geprüft. Für das Backend werden dafür `JUnit Jupiter` und `maven` verwendet. Für das Frontend werden geeignete
Testframeworks eingesetzt (z.B. Jest oder ein vergleichbares Tool).

Die Testklassen werden nach dem Schema {Klassenname}Test erstellt und im entsprechenden /test-Verzeichnis abgelegt.
Jeder Test enthält eine verständliche Beschreibung sowie aussagekräftige Fehlermeldungen. Auch zentrale Hilfsklassen,
Enums und bereitgestellte Klassen werden getestet, um sicherzustellen, dass sie sich wie erwartet verhalten und bei
zukünftigen Änderungen oder Refaktorierungen keine unerwarteten Fehler entstehen.

Alle automatisierten Tests werden bei jedem Push auf GitHub automatisch ausgeführt. Zusätzlich wird die Testabdeckung
(Test Coverage) gemessen. Diese muss mindestens 80% betragen. Ein Merge in den Main-Branch ist nur möglich, wenn alle
Tests erfolgreich durchlaufen sind.

Klassen oder Komponenten, die sich nicht sinnvoll automatisiert testen lassen (z. B. bestimmte UI-Elemente), werden
manuell getestet. Dafür wird ein Testprotokoll mit allen relevanten Testfällen erstellt.

## Verantwortlichkeiten

Jeder Entwickler ist verantwortlich für die Erstellung der Unit-Tests für die von ihm implementierten Klassen und
Methoden.

Im Rahmen des Pull-Request-Reviews wird überprüft:

- ob ausreichend Tests vorhanden sind
- ob die Tests sinnvoll aufgebaut sind
- ob wichtige Randfälle berücksichtigt wurden

### Zeitplan

Tests werden parallel zur Entwicklung erstellt. Dadurch können Klassen und Methoden unmittelbar nach ihrer
Implementierung überprüft werden.

In manchen Fällen kann es erforderlich sein, nach der Implementierung zusätzliche Testfälle zu ergänzen, um eine
ausreichende Testabdeckung sicherzustellen.

## Mögliche Probleme

Komponenten der Benutzeroberfläche (UI) sind häufig schwer automatisiert zu testen. Dadurch kann es schwieriger sein,
die angestrebte Testabdeckung von 80% zu erreichen.