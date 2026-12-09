# securenotes

API REST Java (Spring Boot) développée dans le cadre du projet d'examen DevSecOps (EPI Digital School). L'application est volontairement simple : l'objectif du projet est le pipeline CI/CD sécurisé qui l'entoure, qui bloque la livraison dès qu'un contrôle de sécurité échoue.

## Technologies

Java 21, Spring Boot 4.2.0, Maven, Spring Boot Actuator, Micrometer (Prometheus), JaCoCo, Docker, GitHub Actions, Prometheus et Grafana.

## Points d'accès de l'API

| Méthode | Chemin | Rôle |
|---|---|---|
| GET | /api/notes | Lister les notes |
| GET | /api/notes/{id} | Lire une note |
| POST | /api/notes | Créer une note (les entrées sont validées, une entrée invalide renvoie 400) |
| GET | /actuator/health | État de santé de l'application |
| GET | /actuator/prometheus | Métriques au format Prometheus |

Chaque réponse porte des en-têtes de sécurité ajoutés par un filtre dédié : `Cache-Control: no-store`, `Cross-Origin-Resource-Policy: same-origin`, `X-Content-Type-Options: nosniff`, `X-Frame-Options: DENY`, `Referrer-Policy: no-referrer` et `Content-Security-Policy: default-src 'none'; frame-ancestors 'none'`.

## Lancer l'application

En local, avec Maven :

```
mvn -B verify
mvn spring-boot:run
```

Avec l'image publiée sur Docker Hub :

```
docker run -d -p 8080:8080 ghadaamira/securenotes:latest
curl http://localhost:8080/actuator/health
```

## Pipeline CI/CD

Le workflow `.github/workflows/ci.yml` se déclenche à chaque push sur `main` et manuellement (`workflow_dispatch`). Les étapes s'exécutent dans cet ordre, et l'échec d'une étape bloquante arrête tout le pipeline.

| Étape | Outil | Bloquant |
|---|---|---|
| Recherche de secrets | Gitleaks | Oui |
| Analyse du Dockerfile | Hadolint | Oui |
| Compilation et tests (9 tests) avec couverture | Maven, JaCoCo | Oui |
| Analyse de la qualité et de la sécurité du code | SonarCloud (Quality Gate) | Oui |
| Construction de l'image et test de démarrage | Docker, curl sur /actuator/health | Oui |
| Analyse de l'image | Trivy (HIGH et CRITICAL) | Oui |
| Rapport de vulnérabilités (toutes sévérités) | Trivy, artefact `trivy-report` | Non |
| Inventaire des composants (SBOM CycloneDX) | Trivy, artefact `sbom.cdx.json` | Non |
| Analyse dynamique de l'application en marche | OWASP ZAP baseline | Oui |
| Publication sur Docker Hub (tag précis et `latest`) | docker/login-action | Après tous les contrôles |
| Signature et vérification de l'image | Cosign (sans clé) | Oui |

L'image n'est publiée qu'une fois tous les contrôles passés. Le tag précis correspond au SHA du commit (`${{ github.sha }}`), ce qui permet de retrouver exactement le code d'une image.

## Choix de sécurité

Toutes les actions GitHub sont épinglées par SHA de commit, avec la version en commentaire. Les permissions du workflow sont réduites au minimum (`contents: read`, plus `id-token: write` uniquement pour la signature Cosign). Le Dockerfile utilise une construction en deux étapes, met à jour les paquets de l'image finale et exécute l'application avec un utilisateur non root. Dependabot vérifie chaque semaine les dépendances Maven, les actions GitHub et l'image Docker. Les mises à jour majeures de Java sont ignorées volontairement.

La règle ZAP ignorée (10049, Non-Storable Content) est documentée dans `.zap/rules.tsv` : c'est une alerte informative qui confirme que l'en-tête `Cache-Control: no-store` fonctionne.

## Vérifier la signature de l'image

```
cosign verify ghadaamira/securenotes:latest \
  --new-bundle-format=false \
  --certificate-identity "https://github.com/ghadaamira-eng/secure-devsecops-project/.github/workflows/ci.yml@refs/heads/main" \
  --certificate-oidc-issuer https://token.actions.githubusercontent.com
```

## Supervision

Le dossier `monitoring/` contient une pile Docker Compose avec l'application, Prometheus et Grafana. Les ports sont exposés uniquement sur `127.0.0.1`.

```
cd monitoring
docker compose up -d
```

| Service | Adresse |
|---|---|
| Application | http://localhost:8080 |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3001 |

Dans Grafana, la source de données Prometheus utilise l'adresse `http://prometheus:9090` (le nom du conteneur, et non `localhost`). Le tableau de bord « securenotes monitoring » regroupe les statistiques de base (uptime, mémoire, CPU, charge), le trafic HTTP, les zones mémoire de la JVM, les threads, le ramasse-miettes et les événements de log.

Pour tout arrêter : `docker compose down`.
'nLast verification on 08/12/2026
'nLast verification on 90-12-2026 08:44
