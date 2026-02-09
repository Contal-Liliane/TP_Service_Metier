package pharmacie.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import org.springframework.transaction.annotation.Transactional;

import jakarta.validation.constraints.Positive;
import lombok.extern.slf4j.Slf4j;
import pharmacie.dao.CommandeRepository;
import pharmacie.dao.DispensaireRepository;
import pharmacie.dao.LigneRepository;
import pharmacie.dao.MedicamentRepository;
import pharmacie.entity.Commande;
import pharmacie.entity.Ligne;

/**
 * Service métier gérant les commandes.
 * Cette classe contient toute la logique métier liée
 * à la création, modification et expédition des commandes.
 */
@Slf4j
@Service
@Validated
public class CommandeService {

    // Accès aux données (DAO / Repository)
    private final CommandeRepository commandeDao;
    private final DispensaireRepository dispensaireDao;
    private final LigneRepository ligneDao;
    private final MedicamentRepository medicamentDao;

    /**
     * Injection des dépendances via le constructeur
     */
    public CommandeService(CommandeRepository commandeDao,
                           DispensaireRepository dispensaireDao,
                           LigneRepository ligneDao,
                           MedicamentRepository medicamentDao) {
        this.commandeDao = commandeDao;
        this.dispensaireDao = dispensaireDao;
        this.ligneDao = ligneDao;
        this.medicamentDao = medicamentDao;
    }

    /**
     * Création d'une nouvelle commande pour un dispensaire donné.
     * - Le dispensaire doit exister
     * - L'adresse de livraison est initialisée avec celle du dispensaire
     * - Une remise de 15 % est appliquée si le dispensaire a déjà commandé plus de 100 articles
     */
    @Transactional
    public Commande creerCommande(@NonNull String dispensaireCode) {
        log.info("Service : Création d'une commande pour {}", dispensaireCode);

        // Récupération du dispensaire (exception si inexistant)
        var dispensaire = dispensaireDao.findById(dispensaireCode).orElseThrow();

        // Création de la commande associée au dispensaire
        var nouvelleCommande = new Commande(dispensaire);

        // Initialisation de l'adresse de livraison
        nouvelleCommande.setAdresseLivraison(dispensaire.getAdresse());

        // Calcul du nombre total d'articles déjà commandés par le dispensaire
        var nbArticles = dispensaireDao.nombreArticlesCommandesPar(dispensaireCode);

        // Application de la remise si la condition est remplie
        if (nbArticles > 100) {
            nouvelleCommande.setRemise(new BigDecimal("0.15"));
        }

        // Sauvegarde de la commande
        commandeDao.save(nouvelleCommande);
        return nouvelleCommande;
    }

    /**
     * Ajout d'une ligne de commande ou mise à jour si elle existe déjà.
     * Règles métier :
     * - La commande doit exister et ne pas être envoyée
     * - Le médicament doit exister et être disponible
     * - La quantité doit être strictement positive
     * - Le stock doit être suffisant
     * - Un médicament ne peut apparaître qu'une seule fois par commande
     */
    @Transactional
    public Ligne ajouterLigne(int commandeNum, int medicamentRef, @Positive int quantite) {
        log.info("Service : Ajout de {} unités du médicament {} à la commande {}", quantite, medicamentRef, commandeNum);

        // Vérification de l'existence de la commande
        var commande = commandeDao.findById(commandeNum).orElseThrow();

        // Interdiction de modifier une commande déjà envoyée
        if (commande.getEnvoyeele() != null) {
            throw new IllegalStateException("La commande est déjà envoyée");
        }

        // Vérification de l'existence du médicament
        var medicament = medicamentDao.findById(medicamentRef).orElseThrow();

        // Vérification de la disponibilité du médicament
        if (medicament.isIndisponible()) {
            throw new IllegalStateException("Le médicament est indisponible");
        }

        // Vér
