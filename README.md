# Écran de Mosquée (Java 17 + Swing + SQLite)

Application de bureau en couches pour afficher en plein écran les horaires de prière d'une mosquée, les comptes à rebours d'adhan et d'iqama, le calendrier hijri, les annonces et des contenus religieux contextuels.

## Architecture en couches

```text
ui (Swing, lecture seule + admin)
  └── service (calcul astronomique, iqama, hijri, planificateur, contenu, auth, export)
        └── dao (requêtes JDBC SQLite uniquement)
              └── base SQLite (mosquee.db)
```

- Les fenêtres sont découpées : `ui.display` (composants de l’écran) et `ui.admin` (un fichier par onglet).
- **Aucun SQL** en dehors de `dao` (et `config.DatabaseInitializer`).
- **Aucune valeur métier écrite en dur** : ville, coordonnées, fuseau horaire, méthode de calcul, décalages et thèmes sont stockés dans SQLite.

## Prérequis

- **Java 17** (ou supérieur)
- **Maven 3.8+**

## Commandes Maven

```bash
# Lancer tous les tests unitaires et d'intégration (JUnit 5)
mvn test

# Compiler et démarrer l'interface graphique
mvn compile exec:java '-Dexec.mainClass=com.mosquee.Main'
# Générer le JAR (il n'inclut pas le pilote SQLite : utilisez la commande ci-dessus pour lancer)
mvn package
```

## Raccourcis clavier sur l'écran d'affichage

- `Ctrl + Alt + A` : Ouvrir la connexion administrateur (puis le panneau d'administration)
- `Ctrl + P` (ou le bouton ☰ en haut à gauche de l'écran) : langue, chiffres, pays, ville, mosquée, thème et format de l'heure, sans mot de passe
- `F11` : Basculer en mode plein écran sans bordure

## Premier lancement

1. Au premier démarrage, l'application demande de créer le mot de passe de l'**administrateur unique** (stocké haché avec **PBKDF2 + sel aléatoire**).
2. Après 5 tentatives de connexion échouées, l'accès admin est temporairement bloqué pendant 5 minutes.

## Dossier des données

`mosquee.db`, `sounds/` et `rappels.txt` sont cherchés, dans l'ordre :

1. dans le dossier donné par `-Dmosquee.home=/chemin` ;
2. dans le dossier courant s'il contient déjà `mosquee.db` ;
3. à côté du JAR ;
4. sinon dans le dossier courant (lancement par Maven).

Le dossier à côté du JAR doit être accessible en écriture.

## Iqama au micro

Le micro est **désactivé par défaut**. Pour l'activer, lancez l'application avec `-Dmic.actif=true` :

```bash
mvn compile exec:java '-Dexec.mainClass=com.mosquee.Main' '-Dmic.actif=true'
```

Pendant le compte à rebours d'iqama, après 30 s, un son continu d'environ 1,5 s déclenche l'iqama. Le seuil (0 à 100, 25 par défaut) se règle avec `-Dmic.seuil=40`. Aucun son n'est enregistré. Sans micro, la minuterie fonctionne seule.

Attention : tout bruit assez fort (conversation, enfants) peut déclencher l'iqama.

## Rappels (`rappels.txt`)

Une ligne par rappel : `minutes.BEFORE|AFTER.prière.(message)`, avec `FAJR`, `SHRQ` (lever du soleil), `DOHR`, `ASSR`, `MGRB` ou `ISHA`.

```text
15.BEFORE.FAJR.(Salam alaykoum)
10.AFTER.ISHA.(Fermeture de la mosquée dans 20 minutes)
```

Le message s'affiche 12 secondes. Le fichier est relu en continu ; les lignes non reconnues sont ignorées.

## Tests de l'interface

Le test des fenêtres est ignoré sans affichage graphique. Sur un serveur Linux : `xvfb-run mvn test`.

## Fichiers audio (`.wav`) et Coran (Tanzil)

- **Audio** : placez vos fichiers `.wav` dans un dossier `sounds/` à côté du projet (par exemple `sounds/default.wav`). Si aucun fichier `.wav` n'est présent, un signal sonore doux de secours est joué via `javax.sound.sampled`.
- **Texte du Coran** : aucun verset n'est écrit en dur. Dans l'onglet **Contenu & Coran** du panneau admin, utilisez **« Importer fichier Tanzil (.txt) »** avec un fichier téléchargé depuis [tanzil.net](https://tanzil.net) au format `sourate|verset|texte`.