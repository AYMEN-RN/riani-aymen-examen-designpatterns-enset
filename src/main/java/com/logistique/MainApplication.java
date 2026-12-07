package com.logistique;

import com.logistique.aspect.AspectProxyFactory;
import com.logistique.aspect.ExpeditionService;
import com.logistique.aspect.ExpeditionServiceImpl;
import com.logistique.aspect.SecurityAccessException;
import com.logistique.aspect.SecurityContext;
import com.logistique.builder.ExpeditionBuilder;
import com.logistique.builder.OptionTroncon;
import com.logistique.factory.TronconFactory;
import com.logistique.model.Colis;
import com.logistique.model.Expedition;
import com.logistique.model.LogistiqueException;
import com.logistique.model.Site;
import com.logistique.model.TypeSite;
import com.logistique.model.troncon.OptionManutentionSpeciale;
import com.logistique.model.troncon.OptionSuiviRenforce;
import com.logistique.model.troncon.Troncon;
import com.logistique.observer.ServiceInformationClient;
import com.logistique.observer.TableauDeBord;
import com.logistique.pricing.AncienCalculateur;
import com.logistique.pricing.CalculateurAdapter;
import com.logistique.pricing.TarifExpress;
import com.logistique.pricing.TarifStandard;

import java.util.Locale;
import java.util.logging.ConsoleHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public final class MainApplication {

    private MainApplication() {
    }

    public static void main(String[] args) {
        configurerJournalisation();

        Site casablanca = new Site("CASA", "Casablanca", TypeSite.DEPOT);
        Site rabat = new Site("RABAT", "Rabat", TypeSite.CENTRE_TRI);
        Site kenitra = new Site("KENITRA", "Kenitra", TypeSite.POINT_RELAIS);

        titre("CAS 1 - Creation des sites");
        afficher("Site 1 : %s [%s]", casablanca.nom(), casablanca.type());
        afficher("Site 2 : %s [%s]", rabat.nom(), rabat.type());
        afficher("Site 3 : %s [%s]", kenitra.nom(), kenitra.type());

        Troncon casaRabat = TronconFactory.creer(casablanca, rabat, 90.0);
        Troncon rabatKenitra = TronconFactory.creer(rabat, kenitra, 40.0);

        Expedition expedition = new Expedition("EXP-DEMO", new Colis("COLIS-001", 10.0));
        expedition.ajouterTroncon(casaRabat);
        expedition.ajouterTroncon(rabatKenitra);

        titre("CAS 2 - Strategy : Tarif standard puis bascule dynamique vers Express");
        afficher("Politique initiale : TarifStandard");
        double coutStandard = expedition.estimerCout();
        afficher("Cout total (90 km + 40 km, 10 kg) : %.2f DH", coutStandard);

        casaRabat.setPolitiqueTarifaire(new TarifExpress());
        rabatKenitra.setPolitiqueTarifaire(new TarifExpress());
        double coutExpress = expedition.estimerCout();
        afficher("Politique basculee : TarifExpress");
        afficher("Nouveau cout total : %.2f DH", coutExpress);

        titre("CAS 3 - Adapter : ancien calculateur en centimes / grammes");
        CalculateurAdapter adapter = new CalculateurAdapter(new AncienCalculateur());
        Troncon tronconAdapter = TronconFactory.creer(casablanca, rabat, 90.0, adapter);
        double coutAdapter = tronconAdapter.calculerCout(10.0);
        afficher("Troncon Casablanca -> Rabat (90 km, 10 kg) via Adapter : %.2f DH", coutAdapter);

        titre("CAS 4 - Decorator : options cumulables (suivi renforce + manutention speciale)");
        Troncon tronconBase = TronconFactory.creer(casablanca, rabat, 90.0, new TarifStandard());
        Troncon tronconDecore = new OptionManutentionSpeciale(
                new OptionSuiviRenforce(tronconBase));
        double coutBase = tronconBase.calculerCout(10.0);
        double coutDecore = tronconDecore.calculerCout(10.0);
        afficher("Cout sans option            : %.2f DH", coutBase);
        afficher("Cout avec +3 DH et +7 DH    : %.2f DH", coutDecore);

        titre("CAS 5 - Observer : enregistrement du tableau de bord et du service client");
        expedition.attacher(new TableauDeBord());
        expedition.attacher(new ServiceInformationClient());
        afficher("2 observateurs attaches a l'expedition %s", expedition.getId());

        titre("CAS 6 - State : cycle de vie complet de l'expedition");
        Expedition expeditionVide = new Expedition("EXP-VIDE", new Colis("COLIS-VIDE", 5.0));
        try {
            expeditionVide.expedier();
        } catch (LogistiqueException e) {
            afficher("REJET itineraire vide : %s", e.getMessage());
        }

        Expedition expeditionNonContigue = new Expedition("EXP-COUPE", new Colis("COLIS-COUPE", 5.0));
        expeditionNonContigue.ajouterTroncon(TronconFactory.creer(casablanca, rabat, 90.0));
        expeditionNonContigue.ajouterTroncon(TronconFactory.creer(casablanca, kenitra, 150.0));
        try {
            expeditionNonContigue.expedier();
        } catch (LogistiqueException e) {
            afficher("REJET itineraire non contigu : %s", e.getMessage());
        }

        afficher("Validation de l'itineraire de %s...", expedition.getId());
        expedition.verifierItineraire();
        afficher("Itineraire valide : contigu et non vide");
        expedition.expedier();
        afficher("Etat courant : %s", expedition.getEtat().getNomEtat());

        Troncon rabatKenitraBis = TronconFactory.creer(rabat, kenitra, 40.0);
        try {
            expedition.ajouterTroncon(rabatKenitraBis);
        } catch (LogistiqueException e) {
            afficher("REJET modification en transit : %s", e.getMessage());
        }

        expedition.confirmerLivraison();
        afficher("Etat final : %s", expedition.getEtat().getNomEtat());

        titre("CAS 7 - AOP / RBAC : controle d'acces par Dynamic Proxy");
        Expedition expeditionSecurisee = new ExpeditionBuilder()
                .avecColis("COLIS-SECU", 8.0)
                .ajouterEtape(casablanca, rabat, 90.0, new TarifStandard(), OptionTroncon.SUIVI_RENFORCE)
                .ajouterEtape(rabat, kenitra, 40.0, new TarifStandard())
                .build();

        ExpeditionService service = AspectProxyFactory.createProxy(
                new ExpeditionServiceImpl(), ExpeditionService.class);
        SecurityContext securite = SecurityContext.getInstance();

        securite.login("client.dupont", "CLIENT");
        afficher("Connexion : client.dupont / CLIENT");
        afficher("Etat avant tentative : %s, troncons = %d",
                expeditionSecurisee.getEtat().getNomEtat(), expeditionSecurisee.getTroncons().size());
        try {
            service.expedierColis(expeditionSecurisee);
        } catch (SecurityAccessException e) {
            afficher("ACCES REFUSE : %s", e.getMessage());
        }
        afficher("Etat apres refus : %s, troncons = %d",
                expeditionSecurisee.getEtat().getNomEtat(), expeditionSecurisee.getTroncons().size());

        securite.login("agent.martin", "AGENT");
        afficher("Connexion : agent.martin / AGENT");
        double estimation = service.obtenirEstimation(expeditionSecurisee);
        afficher("Estimation via proxy : %.2f DH", estimation);
        service.expedierColis(expeditionSecurisee);
        afficher("Etat apres expedition : %s", expeditionSecurisee.getEtat().getNomEtat());
        service.confirmerLivraisonColis(expeditionSecurisee);
        afficher("Etat apres confirmation : %s", expeditionSecurisee.getEtat().getNomEtat());

        titre("CAS 8 - Journalisation des aspects : appels et issues");
        double estimationFinale = service.obtenirEstimation(expeditionSecurisee);
        afficher("Estimation finale : %.2f DH", estimationFinale);
        try {
            service.modifierItineraire(expeditionSecurisee, rabatKenitraBis);
        } catch (LogistiqueException e) {
            afficher("Modification refusee par l'etat : %s", e.getMessage());
        }
        try {
            service.expedierColis(expeditionSecurisee);
        } catch (LogistiqueException e) {
            afficher("Expedition refusee par l'etat : %s", e.getMessage());
        }
        securite.logout();
        afficher("Deconnexion effectuee");
    }

    private static void configurerJournalisation() {
        Logger logger = Logger.getLogger(AspectProxyFactory.class.getName());
        logger.setUseParentHandlers(false);
        ConsoleHandler handler = new ConsoleHandler();
        handler.setFormatter(new SimpleFormatter() {
            @Override
            public String format(java.util.logging.LogRecord record) {
                return record.getMessage() + System.lineSeparator();
            }
        });
        logger.addHandler(handler);
    }

    private static void titre(String titre) {
        System.out.println();
        System.out.println("=".repeat(72));
        System.out.println(titre);
        System.out.println("=".repeat(72));
    }

    private static void afficher(String format, Object... arguments) {
        System.out.printf(Locale.US, format + "%n", arguments);
    }
}
