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
import javafx.scene.control.TextArea;
import javafx.scene.control.TitledPane;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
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
        root.setStyle("-fx-background-color: #ECEFF1;");
        root.setTop(creerEntete());
        root.setCenter(creerContenu());
        root.setBottom(creerConsole());

        Scene scene = new Scene(root, 1120, 760);
        stage.setTitle("Système de Suivi des Expéditions - Logistique");
        stage.setScene(scene);
        stage.show();

        roleBox.getSelectionModel().select("AGENT");
        refresh();
        log("Application démarrée.");
        log("Expédition " + expedition.getId() + " chargée.");
    }

    @Override
    public void stop() {
        securityContext.logout();
    }

    private HBox creerEntete() {
        Label titre = new Label("Système de Suivi des Expéditions - Logistique");
        titre.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;");

        Region espace = new Region();
        HBox.setHgrow(espace, Priority.ALWAYS);

        Label utilisateurLabel = new Label("Utilisateur : utilisateur.fx");
        utilisateurLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #ECEFF1;");

        Label roleLabel = new Label("Rôle :");
        roleLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #ECEFF1;");

        roleBox = new ComboBox<>(FXCollections.observableArrayList("AGENT", "CLIENT"));
        roleBox.setPrefWidth(120);

        statutConnexionLabel = new Label();
        statutConnexionLabel.setStyle("-fx-font-size: 12px; -fx-text-fill: #ECEFF1;");

        roleBox.valueProperty().addListener((observable, ancien, nouveau) -> {
            if (nouveau != null) {
                securityContext.login("utilisateur.fx", nouveau);
                mettreAJourConnexion();
                log("Connexion : utilisateur.fx / " + nouveau);
            }
        });

        HBox entete = new HBox(10, titre, espace, utilisateurLabel, roleLabel, roleBox, statutConnexionLabel);
        entete.setAlignment(Pos.CENTER_LEFT);
        entete.setPadding(new Insets(12, 16, 12, 16));
        entete.setStyle("-fx-background-color: #1A365D;");
        return entete;
    }

    private HBox creerContenu() {
        VBox colonneGauche = new VBox(12);
        HBox.setHgrow(colonneGauche, Priority.ALWAYS);

        TitledPane panneauItineraire = creerPanneauItineraire();
        VBox.setVgrow(panneauItineraire, Priority.ALWAYS);

        colonneGauche.getChildren().addAll(
                creerPanneauColis(),
                panneauItineraire,
                creerPanneauTotal());

        VBox colonneDroite = new VBox();
        colonneDroite.setPrefWidth(300);
        colonneDroite.setMinWidth(300);
        colonneDroite.getChildren().add(creerPanneauActions());

        HBox contenu = new HBox(12, colonneGauche, colonneDroite);
        contenu.setPadding(new Insets(12));
        return contenu;
    }

    private TitledPane creerPanneauColis() {
        GridPane grille = new GridPane();
        grille.setHgap(18);
        grille.setVgap(9);
        grille.setPadding(new Insets(12));

        Label libelleReference = libelleChamp("Référence :");
        Label libellePoids = libelleChamp("Poids :");
        Label libelleEtat = libelleChamp("État courant :");
        Label libelleTarif = libelleChamp("Politique tarifaire :");

        referenceLabel = new Label();
        referenceLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #263238;");

        poidsLabel = new Label();
        poidsLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #263238;");

        badgeLabel = new Label();

        tarifBox = new ComboBox<>(FXCollections.observableArrayList(
                "Standard", "Express", "Legacy (Adapter)"));
        tarifBox.setPrefWidth(170);
        tarifBox.getSelectionModel().select("Standard");
        tarifBox.valueProperty().addListener((observable, ancien, nouveau) -> appliquerPolitique(nouveau));

        grille.add(libelleReference, 0, 0);
        grille.add(referenceLabel, 1, 0);
        grille.add(libellePoids, 0, 1);
        grille.add(poidsLabel, 1, 1);
        grille.add(libelleEtat, 0, 2);
        grille.add(badgeLabel, 1, 2);
        grille.add(libelleTarif, 0, 3);
        grille.add(tarifBox, 1, 3);

        TitledPane panneau = new TitledPane("Informations du colis", grille);
        panneau.setCollapsible(false);
        panneau.setStyle(stylePanneau());
        return panneau;
    }

    private TitledPane creerPanneauItineraire() {
        tronconsView = new ListView<>();
        tronconsView.setFixedCellSize(56);
        tronconsView.setPrefHeight(230);
        tronconsView.setPlaceholder(new Label("Aucun tronçon dans l'itinéraire"));
        tronconsView.setCellFactory(liste -> new TronconCell());

        TitledPane panneau = new TitledPane("Itinéraire", tronconsView);
        panneau.setCollapsible(false);
        panneau.setMaxHeight(Double.MAX_VALUE);
        panneau.setStyle(stylePanneau());
        return panneau;
    }

    private HBox creerPanneauTotal() {
        Label libelle = new Label("Coût total estimé :");
        libelle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #263238;");

        totalLabel = new Label("0.00 DH");
        totalLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1A365D;");

        HBox panneau = new HBox(10, libelle, totalLabel);
        panneau.setAlignment(Pos.CENTER_LEFT);
        panneau.setPadding(new Insets(12));
        panneau.setStyle(stylePanneau());
        return panneau;
    }

    private TitledPane creerPanneauActions() {
        optionSuiviButton = creerBoutonSecondaire("Ajouter Suivi Renforcé (+3 DH)");
        optionSuiviButton.setOnAction(evenement ->
                appliquerOption(OptionTroncon.SUIVI_RENFORCE, "Suivi renforcé (+3 DH)"));

        optionManutentionButton = creerBoutonSecondaire("Ajouter Manutention Spéciale (+7 DH)");
        optionManutentionButton.setOnAction(evenement ->
                appliquerOption(OptionTroncon.MANUTENTION_SPECIALE, "Manutention spéciale (+7 DH)"));

        expedierButton = creerBoutonPrincipal("Expédier l'expédition");
        expedierButton.setOnAction(evenement -> executerActionSecurisee(
                () -> expeditionService.expedierColis(expedition),
                "Expédition lancée par l'AGENT."));

        confirmerButton = creerBoutonPrincipal("Confirmer la livraison");
        confirmerButton.setOnAction(evenement -> executerActionSecurisee(
                () -> expeditionService.confirmerLivraisonColis(expedition),
                "Livraison confirmée par l'AGENT."));

        VBox boite = new VBox(8,
                optionSuiviButton,
                optionManutentionButton,
                expedierButton,
                confirmerButton);
        boite.setPadding(new Insets(12));

        TitledPane panneau = new TitledPane("Actions", boite);
        panneau.setCollapsible(false);
        panneau.setStyle(stylePanneau());
        return panneau;
    }

    private VBox creerConsole() {
        console = new TextArea();
        console.setEditable(false);
        console.setWrapText(false);
        console.setPrefHeight(165);
        console.setStyle("-fx-font-family: 'Courier New'; -fx-font-size: 12px;"
                + "-fx-control-inner-background: white; -fx-border-color: #B0BEC5;");

        Label titre = new Label("Journal des événements / Observateur");
        titre.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #263238;");

        VBox conteneur = new VBox(6, titre, console);
        conteneur.setPadding(new Insets(0, 12, 12, 12));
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
            log("REFUS : les options ne sont modifiables qu'à l'état Préparation.");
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
        statutConnexionLabel.setText(
                role == null ? "Non connecté" : "Connecté (" + role + ")");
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
        String base = "-fx-padding: 2 8; -fx-background-radius: 2; -fx-border-radius: 2;"
                + "-fx-font-size: 11px; -fx-font-weight: bold;";
        return switch (etat) {
            case ETAT_PREPARATION -> base
                    + "-fx-background-color: #FFF3E0; -fx-text-fill: #E65100; -fx-border-color: #FFB74D;";
            case ETAT_EN_TRANSIT -> base
                    + "-fx-background-color: #E3F2FD; -fx-text-fill: #1565C0; -fx-border-color: #64B5F6;";
            case ETAT_LIVREE -> base
                    + "-fx-background-color: #E8F5E9; -fx-text-fill: #2E7D32; -fx-border-color: #81C784;";
            default -> base
                    + "-fx-background-color: #ECEFF1; -fx-text-fill: #263238; -fx-border-color: #B0BEC5;";
        };
    }

    private static String stylePanneau() {
        return "-fx-background-color: white; -fx-border-color: #B0BEC5;"
                + "-fx-border-radius: 3; -fx-background-radius: 3;";
    }

    private static Label libelleChamp(String texte) {
        Label label = new Label(texte);
        label.setStyle("-fx-font-size: 12px; -fx-text-fill: #546E7A;");
        return label;
    }

    private static Button creerBoutonPrincipal(String texte) {
        Button bouton = new Button(texte);
        bouton.setMaxWidth(Double.MAX_VALUE);
        bouton.setStyle("-fx-background-color: #1A365D; -fx-text-fill: white;"
                + "-fx-font-size: 12px; -fx-font-weight: bold;"
                + "-fx-background-radius: 3; -fx-padding: 8 12;");
        return bouton;
    }

    private static Button creerBoutonSecondaire(String texte) {
        Button bouton = new Button(texte);
        bouton.setMaxWidth(Double.MAX_VALUE);
        bouton.setStyle("-fx-background-color: white; -fx-text-fill: #1A365D;"
                + "-fx-border-color: #1A365D; -fx-border-radius: 3;"
                + "-fx-font-size: 12px; -fx-background-radius: 3; -fx-padding: 8 12;");
        return bouton;
    }

    private static String nomPolitique(PolitiqueTarifaire politique) {
        if (politique instanceof TarifExpress) {
            return "Express";
        }
        if (politique instanceof CalculateurAdapter) {
            return "Legacy";
        }
        return "Standard";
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
                    + " : " + libelleEtat(expedition.getEtat().getNomEtat())
                    + " | " + message);
        }
    }

    private final class TronconCell extends ListCell<Troncon> {

        private final Label titre = new Label();
        private final Label details = new Label();
        private final VBox boite = new VBox(3, titre, details);

        private TronconCell() {
            boite.setPadding(new Insets(6, 10, 6, 10));
            titre.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #263238;");
            details.setStyle("-fx-font-size: 11px; -fx-text-fill: #546E7A;");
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
            String texteOptions = options.isEmpty() ? "" : " | " + String.join(", ", options);
            double cout = item.calculerCout(expedition.getColis().poids());

            details.setText(String.format(Locale.US,
                    "%.1f km | %s | %.2f DH%s",
                    item.getDistance(),
                    nomPolitique(item.getPolitiqueTarifaire()),
                    cout,
                    texteOptions));
            setGraphic(boite);
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
