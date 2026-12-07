package com.logistique.ui;

import com.logistique.aspect.AspectProxyFactory;
import com.logistique.aspect.ExpeditionService;
import com.logistique.aspect.ExpeditionServiceImpl;
import com.logistique.aspect.SecurityAccessException;
import com.logistique.aspect.SecurityContext;
import com.logistique.builder.OptionTroncon;
import com.logistique.factory.TronconFactory;
import com.logistique.model.Colis;
import com.logistique.model.Expedition;
import com.logistique.model.LogistiqueException;
import com.logistique.model.Site;
import com.logistique.model.TypeSite;
import com.logistique.model.troncon.Troncon;
import com.logistique.observer.ExpeditionObserver;
import com.logistique.pricing.AncienCalculateur;
import com.logistique.pricing.CalculateurAdapter;
import com.logistique.pricing.PolitiqueTarifaire;
import com.logistique.pricing.TarifExpress;
import com.logistique.pricing.TarifStandard;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public class LogistiqueFxApp extends Application {

    private static final DateTimeFormatter HEURE = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String ETAT_PREPARATION = "PREPARATION";
    private static final String ETAT_EN_TRANSIT = "EN_TRANSIT";
    private static final String ETAT_LIVREE = "LIVREE";

    private final SecurityContext securityContext = SecurityContext.getInstance();
    private final Map<Troncon, List<String>> optionsParTroncon = new IdentityHashMap<>();

    private Expedition expedition;
    private ExpeditionService expeditionService;

    private ComboBox<String> roleBox;
    private ComboBox<String> tarifBox;
    private Label statutConnexionLabel;
    private Label referenceLabel;
    private Label poidsLabel;
    private Label badgeLabel;
    private Label totalLabel;
    private ListView<Troncon> tronconsView;
    private TextArea console;
    private Button optionSuiviButton;
    private Button optionManutentionButton;
    private Button expedierButton;
    private Button confirmerButton;

    @Override
    public void start(Stage stage) {
        configurerJournalisationAspect();

        expedition = creerExpeditionDemo();
        expeditionService = AspectProxyFactory.createProxy(
                new ExpeditionServiceImpl(), ExpeditionService.class);

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #f1f5f9;");
        root.setTop(creerEntete());
        root.setCenter(creerCentre());
        root.setRight(creerPanneauActions());
        root.setBottom(creerConsole());

        Scene scene = new Scene(root, 1180, 800);
        stage.setTitle("Suivi Logistique - Design Patterns (Java 21 / JavaFX)");
        stage.setScene(scene);
        stage.show();

        roleBox.getSelectionModel().select("AGENT");
        refresh();
        log("Application démarrée. Expédition " + expedition.getId() + " chargée.");
        log("Sélectionnez un tronçon puis ajoutez des options décorées.");
        log("Les actions 'Expédier' et 'Confirmer Livraison' exigent le rôle AGENT.");
    }

    @Override
    public void stop() {
        securityContext.logout();
    }

    private HBox creerEntete() {
        Label titre = new Label("Suivi Logistique");
        titre.setStyle("-fx-font-size: 21px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        Label sousTitre = new Label("Strategy • Adapter • Decorator • State • Observer • AOP");
        sousTitre.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        VBox titreBox = new VBox(2, titre, sousTitre);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        Label roleLabel = new Label("Rôle :");
        roleLabel.setStyle("-fx-font-weight: bold; -fx-text-fill: #334155;");

        roleBox = new ComboBox<>(FXCollections.observableArrayList("AGENT", "CLIENT"));
        roleBox.setPrefWidth(140);

        statutConnexionLabel = new Label();
        statutConnexionLabel.setStyle("-fx-font-weight: bold;");

        roleBox.valueProperty().addListener((observable, ancien, nouveau) -> {
            if (nouveau != null) {
                securityContext.login("utilisateur.fx", nouveau);
                mettreAJourConnexion();
                log("Connexion : utilisateur.fx / " + nouveau);
            }
        });

        HBox entete = new HBox(12, titreBox, espace, roleLabel, roleBox, statutConnexionLabel);
        entete.setAlignment(Pos.CENTER_LEFT);
        entete.setPadding(new Insets(14, 22, 14, 22));
        entete.setStyle("-fx-background-color: white;"
                + "-fx-border-color: transparent transparent #e2e8f0 transparent;"
                + "-fx-border-width: 0 0 1 0;");
        return entete;
    }

    private VBox creerCentre() {
        VBox centre = new VBox(14);
        centre.setPadding(new Insets(18, 8, 18, 18));

        VBox carteInfos = new VBox(14);
        carteInfos.setPadding(new Insets(18));
        carteInfos.setStyle(styleCarte());

        Label titre = new Label("Expédition en cours");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        referenceLabel = new Label();
        referenceLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        poidsLabel = new Label();
        poidsLabel.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        badgeLabel = new Label();

        VBox blocReference = new VBox(4, libelleSecondaire("Référence colis"), referenceLabel);
        VBox blocPoids = new VBox(4, libelleSecondaire("Poids"), poidsLabel);
        VBox blocStatut = new VBox(4, libelleSecondaire("Statut courant"), badgeLabel);

        tarifBox = new ComboBox<>(FXCollections.observableArrayList(
                "Standard", "Express", "Legacy (Adapter)"));
        tarifBox.setPrefWidth(170);
        tarifBox.getSelectionModel().select("Standard");
        tarifBox.valueProperty().addListener((observable, ancien, nouveau) -> appliquerPolitique(nouveau));

        VBox blocTarif = new VBox(4, libelleSecondaire("Politique tarifaire"), tarifBox);

        HBox infos = new HBox(36, blocReference, blocPoids, blocStatut, blocTarif);
        infos.setAlignment(Pos.CENTER_LEFT);

        carteInfos.getChildren().addAll(titre, new Separator(), infos);

        VBox carteTroncons = new VBox(10);
        carteTroncons.setPadding(new Insets(18));
        carteTroncons.setStyle(styleCarte());
        VBox.setVgrow(carteTroncons, Priority.ALWAYS);

        Label titreTroncons = new Label("Tronçons de l'itinéraire");
        titreTroncons.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        Label aideTroncons = new Label(
                "Chaque tronçon affiche sa politique, ses options décorées et son coût unitaire.");
        aideTroncons.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        tronconsView = new ListView<>();
        tronconsView.setFixedCellSize(66);
        tronconsView.setPrefHeight(210);
        tronconsView.setPlaceholder(new Label("Aucun tronçon dans l'itinéraire"));
        tronconsView.setCellFactory(liste -> new TronconCell());
        VBox.setVgrow(tronconsView, Priority.ALWAYS);

        carteTroncons.getChildren().addAll(titreTroncons, aideTroncons, tronconsView);

        HBox carteTotal = new HBox(12);
        carteTotal.setAlignment(Pos.CENTER_LEFT);
        carteTotal.setPadding(new Insets(16, 18, 16, 18));
        carteTotal.setStyle(styleCarte());

        Label libelleTotal = new Label("Coût total estimé");
        libelleTotal.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        Label mentionTotal = new Label("Recalculé en temps réel pour le poids du colis");
        mentionTotal.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        VBox totalTexte = new VBox(2, libelleTotal, mentionTotal);
        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        totalLabel = new Label("0.00 DH");
        totalLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #0f766e;");

        carteTotal.getChildren().addAll(totalTexte, espace, totalLabel);

        centre.getChildren().addAll(carteInfos, carteTroncons, carteTotal);
        return centre;
    }

    private VBox creerPanneauActions() {
        VBox panneau = new VBox(10);
        panneau.setPadding(new Insets(18));
        panneau.setPrefWidth(320);
        panneau.setStyle(styleCarte());

        Label titre = new Label("Actions");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #0f172a;");

        Label hintOptions = new Label("Sélectionnez un tronçon dans la liste, puis ajoutez une option.");
        hintOptions.setWrapText(true);
        hintOptions.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        optionSuiviButton = creerBouton("Ajouter Option Suivi (+3 DH)", "#0f766e");
        optionSuiviButton.setOnAction(evenement ->
                appliquerOption(OptionTroncon.SUIVI_RENFORCE, "Suivi renforcé (+3 DH)"));

        optionManutentionButton = creerBouton("Ajouter Option Manutention (+7 DH)", "#b45309");
        optionManutentionButton.setOnAction(evenement ->
                appliquerOption(OptionTroncon.MANUTENTION_SPECIALE, "Manutention spéciale (+7 DH)"));

        expedierButton = creerBouton("Expédier", "#2563eb");
        expedierButton.setOnAction(evenement -> executerActionSecurisee(
                () -> expeditionService.expedierColis(expedition),
                "Expédition lancée par l'AGENT."));

        confirmerButton = creerBouton("Confirmer Livraison", "#16a34a");
        confirmerButton.setOnAction(evenement -> executerActionSecurisee(
                () -> expeditionService.confirmerLivraisonColis(expedition),
                "Livraison confirmée par l'AGENT."));

        Label noteSecurite = new Label(
                "Sécurité RBAC : les deux dernières actions sont annotées "
                        + "@SecuredOperation(role = \"AGENT\") et interceptées par un Dynamic Proxy. "
                        + "En cas de refus, l'expédition reste inchangée.");
        noteSecurite.setWrapText(true);
        noteSecurite.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        Label noteState = new Label(
                "Les options ne sont modifiables qu'à l'état Préparation. "
                        + "L'itinéraire est figé en transit et définitif une fois livré.");
        noteState.setWrapText(true);
        noteState.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        panneau.getChildren().addAll(
                titre,
                new Separator(),
                hintOptions,
                optionSuiviButton,
                optionManutentionButton,
                new Separator(),
                expedierButton,
                confirmerButton,
                new Separator(),
                noteSecurite,
                noteState);

        BorderPane.setMargin(panneau, new Insets(18, 18, 18, 0));
        return panneau;
    }

    private VBox creerConsole() {
        console = new TextArea();
        console.setEditable(false);
        console.setWrapText(false);
        console.setPrefHeight(190);
        console.setStyle("-fx-font-family: Consolas; -fx-font-size: 12px;"
                + "-fx-control-inner-background: #f8fafc; -fx-text-fill: #0f172a;");

        Label titre = new Label("Console d'événements et notifications Observer");
        titre.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        VBox conteneur = new VBox(6, titre, console);
        conteneur.setPadding(new Insets(0, 18, 18, 18));
        return conteneur;
    }

    private Expedition creerExpeditionDemo() {
        Site casablanca = new Site("CASA", "Casablanca", TypeSite.DEPOT);
        Site rabat = new Site("RABAT", "Rabat", TypeSite.CENTRE_TRI);
        Site kenitra = new Site("KENITRA", "Kenitra", TypeSite.POINT_RELAIS);

        Expedition demo = new Expedition("EXP-FX-001", new Colis("COLIS-FX-001", 10.0));
        demo.ajouterTroncon(TronconFactory.creer(casablanca, rabat, 90.0, new TarifStandard()));
        demo.ajouterTroncon(TronconFactory.creer(rabat, kenitra, 40.0, new TarifStandard()));
        demo.attacher(new ConsoleObserver("[TABLEAU DE BORD]"));
        demo.attacher(new ConsoleObserver("[CLIENT]"));
        return demo;
    }

    private void appliquerOption(OptionTroncon option, String libelle) {
        String etat = expedition.getEtat().getNomEtat();
        if (!ETAT_PREPARATION.equals(etat)) {
            log("REFUS : les options ne sont modifiables qu'à l'état Préparation (état courant : "
                    + libelleEtat(etat) + ").");
            refresh();
            return;
        }

        List<Troncon> troncons = expedition.getTroncons();
        if (troncons.isEmpty()) {
            log("REFUS : aucun tronçon à décorer.");
            return;
        }

        int index = tronconsView.getSelectionModel().getSelectedIndex();
        if (index < 0 || index >= troncons.size()) {
            index = 0;
        }

        Troncon ancien = troncons.get(index);
        Troncon nouveau = option.appliquer(ancien);
        remplacerTroncon(index, nouveau);

        List<String> options = new ArrayList<>(optionsParTroncon.getOrDefault(ancien, List.of()));
        options.add(libelle);
        optionsParTroncon.remove(ancien);
        optionsParTroncon.put(nouveau, List.copyOf(options));

        log("Option ajoutée au tronçon " + (index + 1) + " : " + libelle + ".");
        refresh();
        tronconsView.getSelectionModel().select(index);
    }

    private void remplacerTroncon(int index, Troncon nouveau) {
        List<Troncon> actuel = expedition.getTroncons();
        for (int i = actuel.size() - 1; i >= index; i--) {
            expedition.retirerTroncon(i);
        }
        expedition.ajouterTroncon(nouveau);
        for (int i = index + 1; i < actuel.size(); i++) {
            expedition.ajouterTroncon(actuel.get(i));
        }
    }

    private void appliquerPolitique(String choix) {
        if (choix == null) {
            return;
        }
        PolitiqueTarifaire politique = switch (choix) {
            case "Express" -> new TarifExpress();
            case "Legacy (Adapter)" -> new CalculateurAdapter(new AncienCalculateur());
            default -> new TarifStandard();
        };
        for (Troncon troncon : expedition.getTroncons()) {
            troncon.setPolitiqueTarifaire(politique);
        }
        log("Politique tarifaire appliquée : " + choix + ".");
        refresh();
    }

    private void executerActionSecurisee(Runnable action, String messageSucces) {
        try {
            action.run();
            log(messageSucces);
        } catch (SecurityAccessException exception) {
            log("ACCÈS REFUSÉ : " + exception.getMessage());
            log("L'état de l'expédition et son itinéraire restent inchangés.");
        } catch (LogistiqueException exception) {
            log("ÉCHEC : " + exception.getMessage());
        } finally {
            refresh();
        }
    }

    private void refresh() {
        int selection = tronconsView.getSelectionModel().getSelectedIndex();
        List<Troncon> troncons = expedition.getTroncons();
        tronconsView.setItems(FXCollections.observableArrayList(troncons));
        if (!troncons.isEmpty()) {
            int index = (selection >= 0 && selection < troncons.size()) ? selection : 0;
            tronconsView.getSelectionModel().select(index);
        }

        referenceLabel.setText(expedition.getColis().reference());
        poidsLabel.setText(String.format(Locale.US, "%.2f kg", expedition.getColis().poids()));

        String etat = expedition.getEtat().getNomEtat();
        badgeLabel.setText(libelleEtat(etat));
        badgeLabel.setStyle(styleBadge(etat));

        try {
            totalLabel.setText(String.format(Locale.US, "%.2f DH", expedition.estimerCout()));
        } catch (LogistiqueException exception) {
            totalLabel.setText("—");
        }

        boolean preparation = ETAT_PREPARATION.equals(etat);
        boolean transit = ETAT_EN_TRANSIT.equals(etat);
        optionSuiviButton.setDisable(!preparation);
        optionManutentionButton.setDisable(!preparation);
        expedierButton.setDisable(!preparation);
        confirmerButton.setDisable(!transit);
    }

    private void mettreAJourConnexion() {
        String role = securityContext.getCurrentRole();
        if (role == null) {
            statutConnexionLabel.setText("Non connecté");
            statutConnexionLabel.setStyle("-fx-text-fill: #b91c1c; -fx-font-weight: bold;");
        } else {
            statutConnexionLabel.setText(
                    "Connecté : " + securityContext.getCurrentUser() + " (" + role + ")");
            statutConnexionLabel.setStyle("-fx-text-fill: #166534; -fx-font-weight: bold;");
        }
    }

    private void configurerJournalisationAspect() {
        Logger logger = Logger.getLogger(AspectProxyFactory.class.getName());
        logger.setUseParentHandlers(false);
        logger.setLevel(Level.INFO);
        for (Handler handler : logger.getHandlers()) {
            logger.removeHandler(handler);
        }
        Handler handlerConsole = new Handler() {
            @Override
            public void publish(LogRecord record) {
                if (isLoggable(record)) {
                    appendBrut(record.getMessage());
                }
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        handlerConsole.setLevel(Level.ALL);
        logger.addHandler(handlerConsole);
    }

    private void log(String message) {
        appendConsole("[" + LocalTime.now().format(HEURE) + "] " + message);
    }

    private void appendConsole(String ligne) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> appendConsole(ligne));
            return;
        }
        if (console == null) {
            return;
        }
        console.appendText(ligne + System.lineSeparator());
        console.setScrollTop(Double.MAX_VALUE);
    }

    private void appendBrut(String ligne) {
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> appendBrut(ligne));
            return;
        }
        if (console == null) {
            return;
        }
        console.appendText(ligne + System.lineSeparator());
        console.setScrollTop(Double.MAX_VALUE);
    }

    private static String libelleEtat(String etat) {
        return switch (etat) {
            case ETAT_PREPARATION -> "Préparation";
            case ETAT_EN_TRANSIT -> "En Transit";
            case ETAT_LIVREE -> "Livrée";
            default -> etat;
        };
    }

    private static String styleBadge(String etat) {
        String commun = "-fx-background-radius: 999; -fx-padding: 4 12;"
                + "-fx-font-weight: bold; -fx-font-size: 12px;";
        return switch (etat) {
            case ETAT_PREPARATION -> commun
                    + "-fx-background-color: #fef3c7; -fx-text-fill: #92400e;";
            case ETAT_EN_TRANSIT -> commun
                    + "-fx-background-color: #dbeafe; -fx-text-fill: #1d4ed8;";
            case ETAT_LIVREE -> commun
                    + "-fx-background-color: #dcfce7; -fx-text-fill: #166534;";
            default -> commun + "-fx-background-color: #e2e8f0; -fx-text-fill: #334155;";
        };
    }

    private static String styleCarte() {
        return "-fx-background-color: white; -fx-background-radius: 14;"
                + "-fx-effect: dropshadow(gaussian, rgba(15,23,42,0.10), 16, 0, 0, 4);";
    }

    private static Label libelleSecondaire(String texte) {
        Label label = new Label(texte);
        label.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        return label;
    }

    private static Button creerBouton(String texte, String couleur) {
        Button bouton = new Button(texte);
        bouton.setMaxWidth(Double.MAX_VALUE);
        bouton.setStyle("-fx-background-color: " + couleur + "; -fx-text-fill: white;"
                + "-fx-font-weight: bold; -fx-background-radius: 8; -fx-padding: 10 14;");
        return bouton;
    }

    private final class ConsoleObserver implements ExpeditionObserver {

        private final String prefixe;

        private ConsoleObserver(String prefixe) {
            this.prefixe = prefixe;
        }

        @Override
        public void actualiser(Expedition expedition, String message) {
            Objects.requireNonNull(expedition, "L'expédition ne peut pas être null");
            appendConsole("[" + LocalTime.now().format(HEURE) + "] " + prefixe
                    + " Expédition " + expedition.getId()
                    + " → " + libelleEtat(expedition.getEtat().getNomEtat())
                    + " | " + message);
        }
    }

    private final class TronconCell extends ListCell<Troncon> {

        private final Label titre = new Label();
        private final Label details = new Label();
        private final VBox boite = new VBox(4, titre, details);

        private TronconCell() {
            boite.setPadding(new Insets(8, 12, 8, 12));
            titre.setStyle("-fx-font-weight: bold; -fx-text-fill: #0f172a;");
            details.setStyle("-fx-font-size: 12px; -fx-text-fill: #475569;");
        }

        @Override
        protected void updateItem(Troncon item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setGraphic(null);
                return;
            }

            titre.setText(item.getDepart().nom() + " → " + item.getArrivee().nom());

            List<String> options = optionsParTroncon.getOrDefault(item, List.of());
            String texteOptions = options.isEmpty() ? "Sans option" : String.join(", ", options);
            double cout = item.calculerCout(expedition.getColis().poids());

            details.setText(String.format(Locale.US,
                    "%.1f km • %s • %s • Coût : %.2f DH",
                    item.getDistance(),
                    item.getPolitiqueTarifaire().getClass().getSimpleName(),
                    texteOptions,
                    cout));
            setGraphic(boite);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
