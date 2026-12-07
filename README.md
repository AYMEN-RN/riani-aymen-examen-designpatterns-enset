# Logistique — Examen Design Patterns (Java 21)

Application console démontrant la mise en œuvre combinée des design patterns **Strategy**, **Adapter**, **Decorator**, **State**, **Observer**, **Factory**, **Builder** et **AOP / RBAC** (Dynamic Proxy + annotations) dans un domaine logistique (sites, colis, tronçons, expéditions).

## Prérequis

- **JDK 21** (`JAVA_HOME` pointant vers un JDK 21)
- **Maven 3.9+**

## Compilation et exécution

```bash
mvn clean package
java -jar target/logistique-1.0.0-SNAPSHOT.jar
```

Ou sans packaging :

```bash
mvn compile
java -cp target/classes com.logistique.MainApplication
```

Sous PowerShell, le séparateur de classpath est `;` (une seule classe ici, donc `-cp target/classes` suffit).

## Structure du projet

```
pom.xml
src/main/java/com/logistique/
├── app/
│   └── MainApplication.java          # Démo des 8 cas
├── aspect/                           # AOP natif + RBAC
│   ├── SecuredOperation.java         # Annotation @SecuredOperation(role = "...")
│   ├── SecurityContext.java          # Singleton + ThreadLocal (user / role)
│   ├── SecurityAccessException.java
│   ├── ExpeditionService.java
│   ├── ExpeditionServiceImpl.java
│   └── AspectProxyFactory.java       # java.lang.reflect.Proxy
├── builder/
│   ├── ExpeditionBuilder.java        # Fluent API + validation d'intégrité
│   └── OptionTroncon.java            # Options cumulables du builder
├── factory/
│   └── TronconFactory.java           # Création de tronçons (politique par défaut)
├── model/
│   ├── TypeSite.java                 # Enum DEPOT / CENTRE_TRI / POINT_RELAIS
│   ├── Site.java                     # Record validé
│   ├── Colis.java                    # Record validé (poids > 0)
│   ├── Expedition.java               # Contexte State + sujet Observer
│   ├── LogistiqueException.java
│   └── troncon/                      # Decorator
│       ├── Troncon.java
│       ├── TronconBase.java
│       ├── OptionTronconDecorator.java
│       ├── OptionSuiviRenforce.java          # +3.0 DH
│       └── OptionManutentionSpeciale.java    # +7.0 DH
├── observer/
│   ├── ExpeditionObserver.java
│   ├── TableauDeBord.java
│   └── ServiceInformationClient.java
├── pricing/                          # Strategy + Adapter
│   ├── PolitiqueTarifaire.java
│   ├── TarifStandard.java
│   ├── TarifExpress.java
│   ├── AncienCalculateur.java        # Legacy : centimes / grammes
│   └── CalculateurAdapter.java
└── state/                            # State
    ├── EtatExpedition.java
    ├── EtatPreparation.java
    ├── EtatEnTransit.java
    └── EtatLivree.java
```

## Patterns implémentés

| Pattern | Rôle | Classes clés |
|---|---|---|
| **Strategy** | Politique de tarification interchangeable | `PolitiqueTarifaire`, `TarifStandard`, `TarifExpress` |
| **Adapter** | Adaptation du calculateur legacy (centimes/grammes) | `AncienCalculateur`, `CalculateurAdapter` |
| **Decorator** | Options cumulables sur un tronçon | `Troncon`, `OptionTronconDecorator`, `OptionSuiviRenforce`, `OptionManutentionSpeciale` |
| **State** | Cycle de vie de l'expédition | `EtatExpedition`, `EtatPreparation`, `EtatEnTransit`, `EtatLivree` |
| **Observer** | Notification des changements d'état | `ExpeditionObserver`, `TableauDeBord`, `ServiceInformationClient` |
| **Factory** | Création de tronçons | `TronconFactory` |
| **Builder** | Construction fluent et validée d'une expédition | `ExpeditionBuilder`, `OptionTroncon` |
| **AOP / RBAC** | Journalisation + contrôle d'accès par proxy dynamique | `AspectProxyFactory`, `@SecuredOperation`, `SecurityContext` |

## Déroulé de la démonstration (`MainApplication`)

1. **Cas 1** — Création des sites : Casablanca (DÉPÔT) → Rabat (CENTRE_TRI) → Kénitra (POINT_RELAIS).
2. **Cas 2** — Coût avec `TarifStandard`, puis bascule dynamique vers `TarifExpress` (Strategy).
   - Standard (90 km + 40 km, 10 kg) : **50.40 DH**
   - Express : **75.60 DH**
3. **Cas 3** — Calcul via `CalculateurAdapter` (legacy centimes/grammes) : **209.00 DH** pour 90 km / 10 kg.
4. **Cas 4** — Cumul des options Decorator : 27.20 DH → **37.20 DH** (+3 DH suivi renforcé, +7 DH manutention spéciale).
5. **Cas 5** — Attachement de `TableauDeBord` et `ServiceInformationClient`.
6. **Cas 6** — State :
   - rejet d'un itinéraire vide ;
   - rejet d'un itinéraire non contigu ;
   - expédition réussie (notifications Observer) ;
   - rejet de modification en transit ;
   - confirmation de livraison (état terminal).
7. **Cas 7** — Sécurité AOP :
   - appel avec rôle `CLIENT` → `SecurityAccessException`, état et itinéraire inchangés ;
   - connexion `AGENT` → estimation, expédition et confirmation acceptées.
8. **Cas 8** — Journalisation des aspects : chaque appel est tracé avec horodatage, utilisateur/rôle, arguments et issue (`SUCCES` ou `EXCEPTION: [Type]`).

## Règles métier et validations

- `Site` : `code`, `nom`, `type` non nuls ; `code` et `nom` non vides.
- `Colis` : référence non vide ; `poids` fini et **strictement positif**.
- `TronconBase` : sites non nuls ; distance finie et **strictement positive**.
- Itinéraire valide : au moins un tronçon et contiguïté `arrivee[i] == depart[i+1]`.
- `@SecuredOperation(role = "AGENT")` : rôle courant comparé (insensible à la casse) avant toute invocation ; en cas de refus, la cible n'est jamais appelée.

## Notes techniques

- **Aucune dépendance AOP externe** : `java.lang.reflect.Proxy`, `InvocationHandler` et annotations `RUNTIME`.
- `SecurityContext` est un **singleton** dont l'utilisateur et le rôle sont stockés dans des `ThreadLocal` (isolation par thread, `logout()` nettoie).
- Les `ExpeditionObserver` sont conservés dans une `CopyOnWriteArrayList` pour une notification sûre.
- JavaFX (`javafx-controls`, `javafx-fxml`) est déclaré en scope `provided` pour le socle applicatif ; la démo console n'en dépend pas.
- JUnit Jupiter 5.10.0 est disponible en scope `test`.
