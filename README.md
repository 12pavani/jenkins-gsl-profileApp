<div align="center">

![Profile App CI/CD banner](https://capsule-render.vercel.app/api?type=waving&color=0:0072ff,100:00c6ff&height=190&section=header&text=Profile%20App%20CI%2FCD&fontSize=42&fontColor=ffffff&animation=fadeIn&fontAlignY=38)

**Automated CI/CD for Docker Compose and Kubernetes Using a Jenkins Shared Library**

![Animated project description](https://readme-typing-svg.demolab.com?font=Fira+Code&size=16&duration=2500&pause=800&color=00AEEF&center=true&vCenter=true&width=650&lines=Automated+Build+%7C+Deploy+%7C+Verify;Jenkins+Shared+Libraries+%7C+Groovy;Docker+Compose+%7C+Kubernetes+%7C+Docker+Hub;End-to-End+DevOps+Automation)

[![Application repository](https://img.shields.io/badge/Application-Repository-blue?logo=github)](https://github.com/12pavani/Profile_App)
[![Shared Library repository](https://img.shields.io/badge/Jenkins_Shared_Library-Repository-orange?logo=jenkins)](https://github.com/12pavani/jenkins-gsl-profileApp)
![CI/CD automation](https://img.shields.io/badge/CI%2FCD-Automation-success)
![Docker](https://img.shields.io/badge/Containerization-Docker-2496ED?logo=docker&logoColor=white)
![Kubernetes](https://img.shields.io/badge/Orchestration-Kubernetes-326CE5?logo=kubernetes&logoColor=white)
![Groovy](https://img.shields.io/badge/Pipeline-Groovy-4298B8?logo=apachegroovy&logoColor=white)

[Overview](#overview) | [Preview](#live-application-preview) | [Architecture](#architecture--pipeline-comparison) | [Tech Stack](#tech-stack--jenkins-plugins) | [Setup](#prerequisites--usage) | [Deep Dives](#pipeline-deep-dives) | [Troubleshooting](#troubleshooting--key-learnings) | [Trade-offs](#trade-offs-security--future-enhancements) | [Interview Prep](#interview-prep-cheat-sheet)

</div>

---

## Overview

**In plain English:** this project runs a small web app that shows and edits a personal profile. Jenkins, an automation server, takes the latest code, packages it, publishes it, deploys it and checks that it responds. When it finishes, it emails whether the build passed or failed.

This repository is a reusable Jenkins Shared Library with two deployment flows for [Profile_App](https://github.com/12pavani/Profile_App): **Docker Compose** and **Kubernetes on Minikube**. A `DEPLOYMENT_TYPE` job parameter selects the flow.

**Why two repositories?** [Profile_App](https://github.com/12pavani/Profile_App) holds the application, including its Dockerfiles, Compose file and Kubernetes manifests. [jenkins-gsl-profileApp](https://github.com/12pavani/jenkins-gsl-profileApp) holds the pipeline logic, so it can be changed and reused separately from the app.

| What it automates | How |
|---|---|
| Get the code | Checks out `main` from GitHub |
| Package | Builds frontend and backend Docker images |
| Version | Tags images with the Jenkins build number |
| Publish | Pushes images to Docker Hub |
| Deploy | Starts the stack with Docker Compose, or updates Kubernetes Deployments |
| Verify | Calls the frontend and backend with `curl`; Kubernetes also waits for the rollout |
| Record | Archives container logs (Docker flow) |
| Notify | Sends an HTML email with the result |

## Live Application Preview

![Profile Application UI](ScreenShots/profile-app.png)

## Architecture & Pipeline Comparison

```mermaid
flowchart TD
    A["Push to main<br/>Profile_App"] -->|"webhook via ngrok"| B["Jenkins job"]
    L["jenkins-gsl-profileApp<br/>Shared Library"] --> B
    B --> S{"DEPLOYMENT_TYPE"}
    S -->|DOCKER| C["Build, tag and push images"]
    S -->|KUBERNETES| K["Build, tag and push images"]
    C --> D["Docker Compose<br/>runs the locally built images"]
    D --> E["Health check on localhost"]
    E --> F["Archive logs, prune images"]
    K --> M["Start Minikube"]
    M --> N["kubectl set image<br/>rolling update"]
    N --> O["Verify rollout"]
    O --> P["Test through NGINX Ingress"]
    F --> J["Email result"]
    P --> J
```

The email is sent on success and on failure.

| Area | Docker Compose | Kubernetes |
|---|---|---|
| Script | `profileAppBuildDeployPipeline.groovy` | `profileAppKubernetesPipeline.groovy` |
| Function | `BuildDeployPipeline()` | `KubernetesDeployPipeline()` |
| Shared steps | Cleanup, checkout, build, tag, push | Same |
| Deploy | `docker compose down`, then `up -d` | `kubectl set image` on two Deployments |
| Image source | Local images | Deployments reference the Docker Hub images |
| Verification | `curl` on ports 3000 and 8000 | Rollout status, then `curl` through Ingress |
| Logs | Archived on the build | Not archived |
| Image cleanup | `docker image prune -a -f` | None |
| Failure email | Console log guidance | Failed stage and error message |

| Component | Responsibility |
|---|---|
| GitHub | Hosts both repositories and sends push events |
| ngrok | Gives the local Jenkins server a public URL for the webhook |
| Jenkins + Shared Library | Runs the Groovy pipelines |
| Docker | Builds images and runs the Compose stack |
| Docker Hub | Stores versioned images |
| Docker Compose | Runs frontend (3000), backend (8000), MongoDB (27017) and Mongo Express (8081) |
| Minikube | Runs the local Kubernetes cluster |
| NGINX Ingress Controller | Routes requests to the frontend and backend Services |

## Repository Structure

```text
jenkins-gsl-profileApp/
├── src/
│   └── com/
│       └── pavani/
│           └── pipeline/
│               ├── profileAppBuildDeployPipeline.groovy   # Docker Compose pipeline
│               └── profileAppKubernetesPipeline.groovy    # Kubernetes (Minikube) pipeline
├── vars/
│   └── profileAppGSL.groovy                               # Entry point and dispatcher
├── ScreenShots/
│   └── profile-app.png                                    # Application UI preview
└── README.md                                              # Project documentation
```

## Tech Stack & Jenkins Plugins

![Technology stack icons](https://skillicons.dev/icons?i=jenkins,git,github,docker,kubernetes,bash,linux,ngrok)

| Area | Tools |
|---|---|
| Application | React, Node.js, Express, MongoDB |
| Pipeline | Jenkins, Jenkins Shared Libraries, Groovy, shell, curl |
| Containers | Docker, Docker Compose, Docker Hub |
| Orchestration | Kubernetes, Minikube, kubectl, NGINX Ingress Controller |
| Source and triggers | Git, GitHub, ngrok |
| Jenkins plugins | Pipeline, Git, Credentials, Credentials Binding, Email Extension, Generic Webhook Trigger, Timestamper |

## Prerequisites & Usage

<details>
<summary><b>Setup & Prerequisites (macOS)</b></summary>

**For both flows:** Homebrew, Java, Jenkins LTS, Docker Desktop, Git, ngrok, a GitHub account and a Docker Hub account.

**For Kubernetes, also:** Minikube and kubectl.

```bash
# Verify tools
java -version
git --version
docker --version
docker compose version
brew --version
ngrok version
minikube version
kubectl version --client

# Install and start Jenkins
brew install jenkins-lts
brew services start jenkins-lts
```

Jenkins runs at `http://localhost:8080`. On first launch, unlock it, install plugins and create the admin user.

**PATH:** Jenkins may not see the same PATH as your terminal. To run it in the foreground with Docker available:

```bash
brew services stop jenkins-lts
export PATH=$PATH:/usr/local/bin   # Homebrew may use /opt/homebrew/bin on some Macs
jenkins-lts
```

Check that `docker info` succeeds. This setup used the `desktop-linux` Docker context. For the Kubernetes flow, Jenkins must also find `minikube` and `kubectl`.

</details>

<details>
<summary><b>One-Time Kubernetes Cluster Preparation</b></summary>

The pipeline starts Minikube and updates existing Deployments. It does **not** create Kubernetes resources, so prepare the cluster first, as the same OS user that runs Jenkins.

```bash
minikube start
minikube addons enable ingress
minikube addons enable metrics-server   # needed by the backend HPA

# Not stored in Git: choose your own values
kubectl create secret generic mongodb-secret \
  --from-literal=MONGO_USERNAME='<username>' \
  --from-literal=MONGO_PASSWORD='<password>'

# Run from a clone of Profile_App
kubectl apply -f kubernetes/
```

- The Mongo Express manifest has hardcoded MongoDB credentials. The Secret must match them for Mongo Express to connect.
- The manifests reference fixed image tags. The pipeline replaces the frontend and backend tags on each deployment.
- The manifests set no image pull secret, so the Docker Hub repositories need to be public.

</details>

<details>
<summary><b>Jenkins Library, Job, Parameter and Credentials</b></summary>

**1. Register the library:** Manage Jenkins, System, Global Pipeline Libraries. Choose a name, set default version `main`, use Modern SCM and Git with `https://github.com/12pavani/jenkins-gsl-profileApp.git`.

**2. Create a Pipeline job.** Its name must contain `DEV_Feature_BuildDeploy`. The Docker log-collection step also expects the Compose project name `profileapp_dev_feature_builddeploy`, which matches a job named `profileApp_DEV_Feature_BuildDeploy`.

**3. Add a job parameter** named `DEPLOYMENT_TYPE` (for example, a Choice parameter) with the values `DOCKER` and `KUBERNETES`. The library reads this parameter but does not declare it.

**4. Job script (Jenkinsfile).** It is the same for both flows:

```groovy
@Library('<your-library-name>') _
profileAppGSL()
```

| Run | `DEPLOYMENT_TYPE` |
|---|---|
| Docker Compose deployment | `DOCKER` |
| Kubernetes deployment | `KUBERNETES` |

**5. Add credentials:**

| ID | Use | Type |
|---|---|---|
| `github-cred` | Repository checkout | Git credential |
| `dockerhub-cred` | Docker Hub authentication | Username and Personal Access Token |

**6. Configure email:** set up the Email Extension plugin with working SMTP settings. The recipient address is set in each pipeline script.

</details>

<details>
<summary><b>GitHub Webhook Integration</b></summary>

This is configured in the Jenkins and GitHub web interfaces, not in the pipeline code. It triggers the job for either flow; a webhook build uses the job's `DEPLOYMENT_TYPE` default.

1. Install the **Generic Webhook Trigger** plugin and enable it in the job.
2. Set a strong, unique token.
3. Post content parameter: variable `ref`, expression `$.ref`, type JSONPath.
4. Optional filter: expression `^refs/heads/main$`, text `$ref`.
5. Run `ngrok http 8080` and copy the HTTPS URL.
6. In Profile_App: Settings, Webhooks, Add webhook.

```text
Payload URL : https://<ngrok-domain>/generic-webhook-trigger/invoke?token=<secret-token>
Content type: application/json
Secret      : empty (the token authenticates the request)
Events      : Just the push event
```

Check **Recent Deliveries** in GitHub if a push does not start a build. Never commit the real token.

</details>

## Pipeline Deep Dives

<details>
<summary><b>Entry Point and Deployment Selection</b></summary>

`vars/profileAppGSL.groovy` logs the job name and deployment type, checks the job name, then routes the build:

```groovy
if (env.JOB_NAME.contains('DEV_Feature_BuildDeploy')) {
    if (params.DEPLOYMENT_TYPE == 'DOCKER') {
        def BuildDeployPipelineObj = new profileAppBuildDeployPipeline()
        BuildDeployPipelineObj.BuildDeployPipeline()
    } else if (params.DEPLOYMENT_TYPE == 'KUBERNETES') {
        def KubernetesPipelineObj = new profileAppKubernetesPipeline()
        KubernetesPipelineObj.KubernetesDeployPipeline()
    } else {
        error "Invalid Deployment Type: ${params.DEPLOYMENT_TYPE}"
    }
} else {
    error "No matching pipeline found for Job: ${env.JOB_NAME}"
}
```

*(Excerpt: log messages omitted.)* A wrong job name or deployment type fails before either pipeline starts, so no pipeline email is sent.

</details>

<details>
<summary><b>Shared Stages: Checkout, Build and Publish</b></summary>

Both scripts run these stages in the same order. The code is repeated in each script rather than held in a common helper.

**Execution controls**

- `timeout`: 20 minutes
- `timestamps`: timestamps on console lines
- `node`: allocates the workspace
- Build display name: `Build-<number>`

| Stage | What happens |
|---|---|
| `Cleanup` | `deleteDir()` empties the workspace so earlier files cannot interfere |
| `Check Docker` | `docker info`; stops early with a message if Docker is not running |
| `Checkout` | Checks out `main` of `https://github.com/12pavani/Profile_App.git` with `github-cred` |
| `Git Information` | Prints branch, commit ID, message and author |
| `Build Information` | Prints job name, build number, build URL, node name and workspace |
| `Build Frontend` | Builds `profile-frontend:${BUILD_NUMBER}` |
| `Build Backend` | Builds `profile-backend:${BUILD_NUMBER}` |
| `Verify images` | Lists images matching `profile` |
| `Tag Images` | Adds the `vislavathpavani5123/` namespace |
| `Docker Login` | Logs in with `dockerhub-cred` |
| `Push Images` | Pushes both images |

```bash
docker build -t profile-frontend:${BUILD_NUMBER} frontend
docker build -t profile-backend:${BUILD_NUMBER} backend
docker images | grep "profile"

docker tag profile-frontend:${BUILD_NUMBER} vislavathpavani5123/profile-frontend:${BUILD_NUMBER}
docker tag profile-backend:${BUILD_NUMBER} vislavathpavani5123/profile-backend:${BUILD_NUMBER}

echo "$PASSWORD" | docker login -u "$USERNAME" --password-stdin
docker push vislavathpavani5123/profile-frontend:${BUILD_NUMBER}
docker push vislavathpavani5123/profile-backend:${BUILD_NUMBER}
```

`USERNAME` and `PASSWORD` come from `withCredentials`, so credentials are not hardcoded in the pipeline. Each build number produces its own image tags.

**Git details differ slightly:** the Docker script prints them from shell commands, including `git branch --show-current`. The Kubernetes script stores the commit ID, author and message for its email, and sets the branch label to `main`.

**Docker Hub:** [profile-frontend](https://hub.docker.com/r/vislavathpavani5123/profile-frontend) | [profile-backend](https://hub.docker.com/r/vislavathpavani5123/profile-backend)

</details>

<details>
<summary><b>Docker Compose: Deploy, Verify, Logs and Cleanup</b></summary>

**`Docker Compose`**

```bash
export BUILD_NUMBER=${BUILD_NUMBER}
docker compose down || true
docker compose -f docker-compose.yaml up -d
```

Compose runs the local `profile-*` images built in this job; it does not pull them back from Docker Hub.

**`Health Check`:** `retry(5)`, with a 5-second sleep in each attempt.

```bash
docker ps --filter "name=profileapp_dev_feature_builddeploy"
curl -f http://localhost:3000
curl -f http://localhost:8000/profile
```

`curl -f` fails on HTTP status 400 or higher.

**`Archive Docker Logs` and `Docker Cleanup`**

```bash
docker logs profileapp_dev_feature_builddeploy-profile-frontend-1 > frontend.log 2>&1 || true
docker logs profileapp_dev_feature_builddeploy-profile-backend-1 > backend.log 2>&1 || true
docker image prune -a -f
```

`archiveArtifacts artifacts: '*.log', fingerprint: true` attaches the logs to the build. These stages run only if the earlier stages succeed.

</details>

<details>
<summary><b>Kubernetes: Deploy and Verify Rollout</b></summary>

**`Check Kubernetes`** starts Minikube (Docker was already checked), verifies the client and cluster, and records the active context.

```bash
minikube start
kubectl version --client
kubectl cluster-info
kubectl config current-context
```

**`Deploy Frontend` and `Deploy Backend`** update the existing Deployments, and Kubernetes performs a rolling update.

```bash
kubectl set image deployment/profile-frontend profile-frontend=vislavathpavani5123/profile-frontend:${BUILD_NUMBER}
kubectl set image deployment/profile-backend profile-backend=vislavathpavani5123/profile-backend:${BUILD_NUMBER}
```

**`Verify Deployment`** waits up to 180 seconds for each rollout.

```bash
kubectl rollout status deployment/profile-frontend --timeout=180s
kubectl rollout status deployment/profile-backend --timeout=180s
```

Each result starts as `Not completed` and becomes `Passed` when its rollout succeeds. Both are reported in the email.

</details>

<details>
<summary><b>Kubernetes: Ingress Testing and Port Forwarding</b></summary>

**`Ingress Testing`** starts a temporary Minikube service tunnel in the background:

```bash
minikube service ingress-nginx-controller -n ingress-nginx --url
```

Output goes to `ingress-tunnel.log`. The pipeline waits up to about 30 seconds for an `http://` URL and saves it to `application-url.txt`. It then checks the frontend and the backend API through that URL:

```bash
curl -f --retry 10 --retry-delay 3 --max-time 15 \
    -o /dev/null -w 'Frontend HTTP Status: %{http_code}\n' "$URL/"

curl -f --retry 10 --retry-delay 3 --max-time 15 \
    -o /dev/null -w 'Backend HTTP Status: %{http_code}\n' "$URL/profile"
```

Both checks must pass. The pipeline then port-forwards the backend and pauses for one minute for manual testing:

```bash
kubectl port-forward deployment/profile-backend 8000:8000
```

The port-forward runs in the background (log: `backend-port-forward.log`) and is terminated when the shell step exits. The application URL is temporary and may no longer work by the time the email is read.

</details>

<details>
<summary><b>Error Handling and Email Notifications</b></summary>

Both flows use `try`, `catch` and `finally`. A failure marks the build `FAILURE` and is rethrown. The `finally` block runs the `Email Notification` stage, which sends an HTML email with `emailext` on success or failure to `<recipient-email>`.

The Kubernetes script also tracks the active stage, and records the failed stage and error message.

**Docker email**

- **Subject:** `[STATUS] Profile App | Build #N | main` (failed builds say "Check console log" instead of "main")
- **Always:** status, job, build number, duration, branch, commit ID, author, commit message, trigger
- **On success:** image tags, app URLs, health check result, archived logs link, **Open App** button
- **On failure:** a notice to look for the first error in the console log
- **Commit details:** read from the build's change sets, so they show `N/A` when there are no new commits

**Kubernetes email**

- **Subject:** `[STATUS] Profile App | Kubernetes | Build #N`

| Category | Information |
|---|---|
| Build | Job name, build number, status, duration |
| Deployment | Deployment type and Kubernetes context |
| Docker | Docker Hub username and image tags |
| Kubernetes | Frontend and backend Deployment names |
| Rollout | Frontend and backend rollout status |
| Application | Temporary Ingress application URL |
| Git | Branch, commit ID, author, commit message |
| Jenkins | Triggered by, node name |
| Failure only | Failed stage and error message |

Both emails have **View Console Log** and **Open Build** buttons.

</details>

## Troubleshooting & Key Learnings

<details>
<summary><b>Real Issues Solved</b></summary>

**1. `docker: command not found`**
Docker worked in the terminal but not in Jenkins, because Jenkins had a different PATH. Fixed by starting Jenkins with `/usr/local/bin` on the PATH.

**2. `unauthorized: personal access token is expired`**
Generated a new Docker Hub token with push permission, updated `dockerhub-cred` and reran the build.

**3. Webhook stops after an ngrok restart**
The temporary URL can change. Update the Payload URL in GitHub.

**4. Compose cannot find the images**
The Compose file has no `build:` entries, so build the images first with matching tags:

```bash
export BUILD_NUMBER=local
docker build -t profile-backend:local ./backend
docker build -t profile-frontend:local ./frontend
docker compose up -d
```

Application-level Kubernetes issues are covered in the [Profile_App README](https://github.com/12pavani/Profile_App#readme).

</details>

<details>
<summary><b>Quick Reference: What to Check</b></summary>

| Flow | Symptom | Check first |
|---|---|---|
| Both | "No matching pipeline found" | Job name contains `DEV_Feature_BuildDeploy` |
| Both | "Invalid Deployment Type" | `DEPLOYMENT_TYPE` is `DOCKER` or `KUBERNETES` |
| Both | Docker daemon unreachable | Docker Desktop status and context |
| Both | Git checkout fails | URL, branch, `github-cred` |
| Both | Build fails | Dockerfile, build context, dependencies |
| Both | Push unauthorized | Token validity and permissions |
| Both | Email not delivered | Email Extension and SMTP settings |
| Docker | Image not found in Compose | Image names and tags |
| Docker | Health check fails | Run `docker logs` manually; logs are not archived in this case |
| Docker | Archived logs are empty or show an error | Hardcoded container names |
| Docker | Branch prints blank | Jenkins often checks out a detached HEAD |
| Kubernetes | Deployment not found | Apply the manifests; check context and namespace |
| Kubernetes | `CreateContainerConfigError` | `mongodb-secret` and `mongodb-config` exist |
| Kubernetes | Rollout times out | `kubectl describe pod` and `kubectl logs`: image pull, probes, memory |
| Kubernetes | No Ingress URL | Ingress addon is enabled; see `ingress-tunnel.log` |
| Kubernetes | Ingress check returns an error | Ingress rules, Services and Pod readiness |
| Kubernetes | Port 8000 unavailable | Compose backend may still be running; see `backend-port-forward.log` |
| Kubernetes | Images revert to older tags | Re-applying the manifests restores their fixed tags |

</details>

## Trade-offs, Security & Future Enhancements

| Today | Risk | Improvement |
|---|---|---|
| Compose `down` then `up` | Downtime | Blue-green or rolling deployment, rollback |
| `docker image prune -a -f` | Removes unused images of other projects too | Targeted retention policy |
| Hardcoded container names, URLs and email recipient | Breaks or needs code edits when they change | `docker compose logs`, job parameters |
| Database credentials in the Compose file and Mongo Express manifest | Exposed in Git | Secrets or environment files kept out of Git |
| Build-number tags only | Weaker link to source code | Add commit SHA tags |
| No test or scan stage | Defects and vulnerabilities can ship | Tests, linting, SAST, SCA, image scanning |
| No automatic rollback in Kubernetes | A failed release needs manual recovery | `kubectl rollout undo` on failure |
| Manifests applied by hand | Cluster can drift from Git | Apply manifests in the pipeline, with templated image tags |
| Single-machine Minikube | No node-level high availability | Multi-node or managed cluster |
| Build and publish code repeated in both scripts | Changes must be made twice | Move shared stages into a helper |
| Logs per build (Docker), none archived (Kubernetes) | Limited visibility | Central logging, Prometheus, Grafana |
| Jenkins is the only CI/CD option | Builds depend on a local server and ngrok | Planned: a GitHub Actions workflow with `workflow_dispatch` to choose Docker or Kubernetes |
| Temporary app URL from a Minikube tunnel | The link stops working, and the app isn't publicly reachable through it | Planned: Amazon EKS with AWS Load Balancer Controller (ALB) for a stable public URL, then Route 53 and HTTPS with ACM |

## Interview Prep Cheat Sheet

<details>
<summary><b>1. Can you explain your project?</b></summary>

I built a CI/CD pipeline for a frontend and backend app using a Jenkins Shared Library. It builds two Docker images, tags them with the build number and pushes them to Docker Hub. A parameter then selects Docker Compose or Kubernetes on Minikube. The pipeline verifies the deployment and emails the result.

</details>

<details>
<summary><b>2. Why a Jenkins Shared Library?</b></summary>

It keeps pipeline logic in its own repository, so it is easier to maintain and reuse.

</details>

<details>
<summary><b>3. Jenkinsfile vs. Shared Library?</b></summary>

A Jenkinsfile or job script is the entry point for one job. A Shared Library holds reusable code that jobs call. Here the job calls `profileAppGSL()`, which runs the Docker or Kubernetes function.

</details>

<details>
<summary><b>4. Why Docker?</b></summary>

It packages each component with its runtime dependencies, so frontend and backend can be built and run independently.

</details>

<details>
<summary><b>5. Why Docker Compose?</b></summary>

It defines the frontend, backend, MongoDB and Mongo Express in one file, with a shared network and a data volume.

</details>

<details>
<summary><b>6. How are images versioned?</b></summary>

With the Jenkins build number, so both images from one run share a tag.

</details>

<details>
<summary><b>7. How are Docker Hub credentials handled?</b></summary>

They are stored in Jenkins as `dockerhub-cred`, read with `withCredentials` and passed with `--password-stdin`.

</details>

<details>
<summary><b>8. What Docker issue did you face in Jenkins?</b></summary>

Jenkins could not find the Docker executable because its PATH differed from my terminal's. Starting it with the correct PATH fixed it.

</details>

<details>
<summary><b>9. Why ngrok?</b></summary>

GitHub cannot reach `localhost`. ngrok provides a public HTTPS URL that forwards to Jenkins on port 8080.

</details>

<details>
<summary><b>10. How do you validate a deployment?</b></summary>

With `curl -f` against the frontend and `/profile`. The Docker flow wraps this in `retry(5)`. The Kubernetes flow first waits for both rollouts, then tests through Ingress. This proves the endpoints respond, not that every feature works.

</details>

<details>
<summary><b>11. What happens if the health check fails?</b></summary>

The error reaches `catch`, the build is marked failed and the email is sent. In the Docker flow, log archiving is skipped, which I would fix by moving it into `finally`. In the Kubernetes flow, the email names the failed stage, and there is no automatic rollback.

</details>

<details>
<summary><b>12. How do you collect logs?</b></summary>

In the Docker flow, `docker logs` writes each container's output to a file, and `archiveArtifacts` stores the files with fingerprinting. The Kubernetes flow does not archive Pod logs yet.

</details>

<details>
<summary><b>13. How are failures communicated?</b></summary>

The email is sent from `finally`, so it goes out on success or failure, with the status and a console log link.

</details>

<details>
<summary><b>14. Is this zero-downtime?</b></summary>

The Docker flow is not: old containers stop before new ones start. The Kubernetes flow uses rolling updates with readiness probes, which is designed to keep old Pods serving until new ones are ready. The pipeline does not measure downtime.

</details>

<details>
<summary><b>15. Why offer both Docker Compose and Kubernetes?</b></summary>

Compose is a simple way to run the whole stack on one machine. Kubernetes adds rolling updates, self-healing and autoscaling support. One parameter lets the same job use either.

</details>

<details>
<summary><b>16. How does the pipeline deploy to Kubernetes?</b></summary>

It runs `kubectl set image` on the existing frontend and backend Deployments, then waits with `kubectl rollout status`.

</details>

<details>
<summary><b>17. What would you improve?</b></summary>

Add tests and security scans, archive logs on failure, replace hardcoded names, use targeted cleanup, add rollback and remove the repeated code between the two scripts.

</details>

<details>
<summary><b>18. What did you learn?</b></summary>

How Shared Libraries, webhooks, Docker, registries and Kubernetes fit together, and how to troubleshoot PATH, image tag, authentication and availability problems.

</details>

---

<div align="center">

[Application Repository](https://github.com/12pavani/Profile_App) | [Jenkins Shared Library](https://github.com/12pavani/jenkins-gsl-profileApp)

[![GitHub profile](https://img.shields.io/badge/GitHub-12pavani-181717?style=for-the-badge&logo=github)](https://github.com/12pavani)

</div>
