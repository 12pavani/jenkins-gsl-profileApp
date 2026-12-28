<div align="center">

  <img src="https://capsule-render.vercel.app/api?type=waving&color=0:0072ff,100:00c6ff&height=190&section=header&text=Profile%20App%20CI%2FCD&fontSize=42&fontColor=ffffff&animation=fadeIn&fontAlignY=38" width="100%" alt="Profile App CI/CD banner"/>

  <h2>Automated CI/CD Pipeline Using a Jenkins Shared Library</h2>

  <img src="https://readme-typing-svg.demolab.com?font=Fira+Code&size=16&duration=2500&pause=800&color=00AEEF&center=true&vCenter=true&width=650&lines=Automated+Build+%7C+Deploy+%7C+Verify;Jenkins+Shared+Libraries+%7C+Groovy;Docker+%7C+Docker+Compose+%7C+Docker+Hub;End-to-End+DevOps+Automation" alt="Animated project description"/>

  <p>
    <a href="https://github.com/12pavani/Profile_App"><img src="https://img.shields.io/badge/Application-Repository-blue?logo=github" alt="Application repository"/></a>
    <a href="https://github.com/12pavani/jenkins-gsl-profileApp"><img src="https://img.shields.io/badge/Jenkins_Shared_Library-Repository-orange?logo=jenkins" alt="Shared Library repository"/></a>
    <img src="https://img.shields.io/badge/CI%2FCD-Automation-success" alt="CI/CD automation"/>
    <img src="https://img.shields.io/badge/Containerization-Docker-2496ED?logo=docker&logoColor=white" alt="Docker"/>
    <img src="https://img.shields.io/badge/Pipeline-Groovy-4298B8?logo=apachegroovy&logoColor=white" alt="Groovy"/>
  </p>

  <p>
    <a href="#overview">Overview</a> |
    <a href="#preview">Preview</a> |
    <a href="#architecture">Architecture</a> |
    <a href="#stack">Tech Stack</a> |
    <a href="#deep-dives">Deep Dives</a> |
    <a href="#troubleshooting">Troubleshooting</a> |
    <a href="#tradeoffs">Trade-offs</a> |
    <a href="#interview">Interview Prep</a>
  </p>

</div>

<hr>

<a name="overview"></a>

## Overview

<b>In plain English:</b> this project runs a small web app that shows and edits a personal profile. Jenkins, an automation server, takes the latest code, packages it, publishes it, starts it and checks that it responds. When it finishes, it emails whether the build passed or failed.

<b>Why two repositories?</b> <a href="https://github.com/12pavani/Profile_App">Profile_App</a> holds the application. <a href="https://github.com/12pavani/jenkins-gsl-profileApp">jenkins-gsl-profileApp</a> holds the pipeline, so it can be changed and reused separately from the app.

<table>
  <thead>
    <tr><th>What it automates</th><th>How</th></tr>
  </thead>
  <tbody>
    <tr><td>Get the code</td><td>Checks out <code>main</code> from GitHub</td></tr>
    <tr><td>Package</td><td>Builds frontend and backend Docker images</td></tr>
    <tr><td>Version</td><td>Tags images with the Jenkins build number</td></tr>
    <tr><td>Publish</td><td>Pushes images to Docker Hub</td></tr>
    <tr><td>Deploy</td><td>Starts the stack with Docker Compose</td></tr>
    <tr><td>Verify</td><td>Calls the frontend and backend with <code>curl</code></td></tr>
    <tr><td>Record</td><td>Archives container logs</td></tr>
    <tr><td>Notify</td><td>Sends an HTML email with the result</td></tr>
  </tbody>
</table>

<a name="preview"></a>

## Live Application Preview

<p align="center">
  <img src="ScreenShots/profile-app.png" alt="Profile Application UI" width="800"/>
</p>

<a name="architecture"></a>

## Architecture & CI/CD Flow

```mermaid
flowchart TD
    A["Push to main<br/>Profile_App"] -->|"webhook via ngrok"| B["Jenkins job"]
    L["jenkins-gsl-profileApp<br/>Shared Library"] --> B
    B --> C["Clean, check Docker, checkout"]
    C --> D["Build frontend and backend images"]
    D --> E["Tag with BUILD_NUMBER"]
    E --> F["Push to Docker Hub"]
    F --> G["Docker Compose<br/>runs the locally built images"]
    G --> H["Health check"]
    H --> I["Archive logs, prune images"]
    I --> J["Email result"]
    B -. "on failure" .-> J
```

<table>
  <thead>
    <tr><th>Component</th><th>Responsibility</th></tr>
  </thead>
  <tbody>
    <tr><td>GitHub</td><td>Hosts both repositories and sends push events</td></tr>
    <tr><td>ngrok</td><td>Gives the local Jenkins server a public URL for the webhook</td></tr>
    <tr><td>Jenkins + Shared Library</td><td>Runs the Groovy pipeline</td></tr>
    <tr><td>Docker</td><td>Builds and runs images</td></tr>
    <tr><td>Docker Hub</td><td>Stores versioned images</td></tr>
    <tr><td>Docker Compose</td><td>Runs frontend (3000), backend (8000), MongoDB (27017) and Mongo Express (8081)</td></tr>
  </tbody>
</table>

<a name="stack"></a>

## Tech Stack & Jenkins Plugins

<div align="center">
  <img src="https://skillicons.dev/icons?i=jenkins,git,github,docker,bash,linux,ngrok" alt="Technology stack icons"/>
</div>

<br>

<table>
  <thead>
    <tr><th>Area</th><th>Tools</th></tr>
  </thead>
  <tbody>
    <tr><td>Application</td><td>React, Node.js, Express, MongoDB</td></tr>
    <tr><td>Pipeline</td><td>Jenkins, Groovy, shell</td></tr>
    <tr><td>Containers</td><td>Docker, Docker Compose, Docker Hub</td></tr>
    <tr><td>Source and triggers</td><td>Git, GitHub, ngrok</td></tr>
    <tr><td>Jenkins plugins</td><td>Pipeline, Git, Credentials, Credentials Binding, Email Extension, Generic Webhook Trigger, Timestamper</td></tr>
  </tbody>
</table>

<a name="deep-dives"></a>

## Deep Dives

<details>
<summary><b>Setup & Prerequisites (macOS)</b></summary>
<br>

<b>You need:</b> Homebrew, Java, Jenkins LTS, Docker Desktop, Git, ngrok, a GitHub account and a Docker Hub account.

```bash
# Verify tools
java -version
git --version
docker --version
docker compose version
brew --version
ngrok version

# Install and start Jenkins
brew install jenkins-lts
brew services start jenkins-lts
```

Jenkins runs at <code>http://localhost:8080</code>. On first launch, unlock it, install plugins and create the admin user.

<b>PATH:</b> Jenkins may not see the same PATH as your terminal. To run it in the foreground with Docker available:

```bash
brew services stop jenkins-lts
export PATH=$PATH:/usr/local/bin   # Homebrew may use /opt/homebrew/bin on some Macs
jenkins-lts
```

Check <code>docker info</code> succeeds. This setup used the <code>desktop-linux</code> Docker context.

</details>

<details>
<summary><b>Jenkins Shared Library & Pipeline Execution</b></summary>
<br>

<pre><code>vars/profileAppGSL.groovy                                   # entry point
src/com/pavani/pipeline/profileAppBuildDeployPipeline.groovy  # BuildDeployPipeline()</code></pre>

<b>1. Register the library:</b> Manage Jenkins, System, Global Pipeline Libraries. Choose a name, set default version <code>main</code>, use Modern SCM and Git with <code>https://github.com/12pavani/jenkins-gsl-profileApp.git</code>.

<b>2. Create a Pipeline job.</b> Its name must contain <code>DEV_Feature_BuildDeploy</code>. The log-collection step also expects the Compose project name <code>profileapp_dev_feature_builddeploy</code>, which matches a job named <code>profileApp_DEV_Feature_BuildDeploy</code>.

<b>3. Job script:</b>

<pre><code>@Library('&lt;your-library-name&gt;') _
profileAppGSL()</code></pre>

<b>4. Add credentials:</b>

<table>
  <thead>
    <tr><th>ID</th><th>Use</th><th>Type</th></tr>
  </thead>
  <tbody>
    <tr><td><code>github-cred</code></td><td>Checkout</td><td>Git credential</td></tr>
    <tr><td><code>dockerhub-cred</code></td><td>Image push</td><td>Username and Personal Access Token</td></tr>
  </tbody>
</table>

<b>Execution controls</b>
<ul>
  <li><code>timeout</code>: 20 minutes</li>
  <li><code>timestamps</code>: timestamps on console lines</li>
  <li><code>node</code>: allocates the workspace</li>
  <li><code>deleteDir()</code>: empties the workspace before checkout</li>
  <li>Build display name: <code>Build-&lt;number&gt;</code></li>
  <li><code>docker info</code>: stops early if Docker is unavailable</li>
  <li>Git and build details are printed for traceability</li>
</ul>

</details>

<details>
<summary><b>GitHub Webhook Integration</b></summary>
<br>

This is configured in the Jenkins and GitHub web interfaces, not in the pipeline code.

<ol>
  <li>Install the <b>Generic Webhook Trigger</b> plugin and enable it in the job.</li>
  <li>Set a strong, unique token.</li>
  <li>Post content parameter: variable <code>ref</code>, expression <code>$.ref</code>, type JSONPath.</li>
  <li>Optional filter: expression <code>^refs/heads/main$</code>, text <code>$ref</code>.</li>
  <li>Run <code>ngrok http 8080</code> and copy the HTTPS URL.</li>
  <li>In Profile_App: Settings, Webhooks, Add webhook.</li>
</ol>

<pre><code>Payload URL : https://&lt;ngrok-domain&gt;/generic-webhook-trigger/invoke?token=&lt;secret-token&gt;
Content type: application/json
Secret      : empty (the token authenticates the request)
Events      : Just the push event</code></pre>

Check <b>Recent Deliveries</b> in GitHub if a push does not start a build. Never commit the real token.

</details>

<details>
<summary><b>Docker Build, Tag, Push & Compose Deployment</b></summary>
<br>

```bash
docker build -t profile-frontend:${BUILD_NUMBER} frontend
docker build -t profile-backend:${BUILD_NUMBER} backend
docker images | grep "profile"

docker tag profile-frontend:${BUILD_NUMBER} vislavathpavani5123/profile-frontend:${BUILD_NUMBER}
docker tag profile-backend:${BUILD_NUMBER} vislavathpavani5123/profile-backend:${BUILD_NUMBER}

echo "$PASSWORD" | docker login -u "$USERNAME" --password-stdin
docker push vislavathpavani5123/profile-frontend:${BUILD_NUMBER}
docker push vislavathpavani5123/profile-backend:${BUILD_NUMBER}

export BUILD_NUMBER=${BUILD_NUMBER}
docker compose down || true
docker compose -f docker-compose.yaml up -d
```

<code>USERNAME</code> and <code>PASSWORD</code> come from <code>withCredentials</code>. Compose runs the local <code>profile-*</code> images built in this job; it does not pull them back from Docker Hub.

<b>Docker Hub:</b>
<a href="https://hub.docker.com/r/vislavathpavani5123/profile-frontend">profile-frontend</a> |
<a href="https://hub.docker.com/r/vislavathpavani5123/profile-backend">profile-backend</a>

</details>

<details>
<summary><b>Health Checks, Logs, Cleanup & Notifications</b></summary>
<br>

<b>Health check:</b> <code>retry(5)</code>, with a 5-second sleep in each attempt.

```bash
docker ps --filter "name=profileapp_dev_feature_builddeploy"
curl -f http://localhost:3000
curl -f http://localhost:8000/profile
```

<code>curl -f</code> fails on HTTP status 400 or higher.

<b>Logs and cleanup</b>

```bash
docker logs profileapp_dev_feature_builddeploy-profile-frontend-1 > frontend.log 2>&1 || true
docker logs profileapp_dev_feature_builddeploy-profile-backend-1 > backend.log 2>&1 || true
docker image prune -a -f
```

<code>archiveArtifacts artifacts: '*.log', fingerprint: true</code> attaches the logs to the build. These steps run only if the earlier stages succeed.

<b>Error handling:</b> <code>try/catch</code> marks the build <code>FAILURE</code> and rethrows. <code>finally</code> sends the email with <code>emailext</code> to <code>&lt;recipient-email&gt;</code>.

<ul>
  <li><b>Subject:</b> <code>[STATUS] Profile App | Build #N | main</code> (failed builds say "Check console log" instead of "main")</li>
  <li><b>Body:</b> status, job, duration, commit, author, trigger and console link; successful builds also list image tags, app URLs and archived logs</li>
  <li><b>Requirement:</b> Email Extension plugin with working SMTP settings</li>
</ul>

</details>

<a name="troubleshooting"></a>

## Troubleshooting & Real Issues Solved

<details>
<summary><b>Show issues and fixes</b></summary>
<br>

<b>1. <code>docker: command not found</code></b><br>
Docker worked in the terminal but not in Jenkins, because Jenkins had a different PATH. Fixed by starting Jenkins with <code>/usr/local/bin</code> on the PATH.

<b>2. <code>unauthorized: personal access token is expired</code></b><br>
Generated a new Docker Hub token with push permission, updated <code>dockerhub-cred</code> and reran the build.

<b>3. Webhook stops after an ngrok restart</b><br>
The temporary URL can change. Update the Payload URL in GitHub.

<b>4. Compose cannot find the images</b><br>
The Compose file has no <code>build:</code> entries, so build the images first with matching tags:

```bash
export BUILD_NUMBER=local
docker build -t profile-backend:local ./backend
docker build -t profile-frontend:local ./frontend
docker compose up -d
```

<b>Quick reference</b>

<table>
  <thead>
    <tr><th>Symptom</th><th>Check first</th></tr>
  </thead>
  <tbody>
    <tr><td>"No matching pipeline found"</td><td>Job name contains <code>DEV_Feature_BuildDeploy</code></td></tr>
    <tr><td>Docker daemon unreachable</td><td>Docker Desktop status and context</td></tr>
    <tr><td>Git checkout fails</td><td>URL, branch, <code>github-cred</code></td></tr>
    <tr><td>Build fails</td><td>Dockerfile, build context, dependencies</td></tr>
    <tr><td>Push unauthorized</td><td>Token validity and permissions</td></tr>
    <tr><td>Image not found in Compose</td><td>Image names and tags</td></tr>
    <tr><td>Health check fails</td><td>Run <code>docker logs</code> manually; logs are not archived in this case</td></tr>
    <tr><td>Archived logs are empty or show an error</td><td>Hardcoded container names</td></tr>
    <tr><td>Branch prints blank</td><td>Jenkins often checks out a detached HEAD</td></tr>
    <tr><td>Email not delivered</td><td>Email Extension and SMTP settings</td></tr>
  </tbody>
</table>

</details>

<a name="tradeoffs"></a>

## Trade-offs, Security & Future Enhancements

<table>
  <thead>
    <tr><th>Today</th><th>Risk</th><th>Improvement</th></tr>
  </thead>
  <tbody>
    <tr><td><code>down</code> then <code>up</code></td><td>Downtime</td><td>Blue-green or rolling deployment, rollback</td></tr>
    <tr><td><code>docker image prune -a -f</code></td><td>Removes unused images of other projects too</td><td>Targeted retention policy</td></tr>
    <tr><td>Hardcoded container names and URLs</td><td>Breaks if the project name or host changes</td><td><code>docker compose logs</code>, job parameters</td></tr>
    <tr><td>Database credentials in the Compose file</td><td>Exposed in Git</td><td>Secrets or environment files kept out of Git</td></tr>
    <tr><td>Build-number tags only</td><td>Weaker link to source code</td><td>Add commit SHA tags</td></tr>
    <tr><td>No test or scan stage</td><td>Defects and vulnerabilities can ship</td><td>Tests, linting, SAST, SCA, image scanning</td></tr>
    <tr><td>Compose on one machine</td><td>No scaling or self-healing</td><td>Kubernetes with readiness and liveness probes</td></tr>
    <tr><td>Logs per build</td><td>Limited visibility</td><td>Central logging, Prometheus, Grafana</td></tr>
  </tbody>
</table>

<a name="interview"></a>

## Interview Prep Cheat Sheet

<details><summary><b>1. Can you explain your project?</b></summary><br>
I built a CI/CD pipeline for a frontend and backend app using a Jenkins Shared Library. It builds two Docker images, tags them with the build number, pushes them to Docker Hub, deploys with Docker Compose, checks the endpoints, archives logs and emails the result.
</details>

<details><summary><b>2. Why a Jenkins Shared Library?</b></summary><br>
It keeps pipeline logic in its own repository, so it is easier to maintain and reuse.
</details>

<details><summary><b>3. Jenkinsfile vs. Shared Library?</b></summary><br>
A Jenkinsfile or job script is the entry point for one job. A Shared Library holds reusable code that jobs call. Here the job calls <code>profileAppGSL()</code>, which runs <code>BuildDeployPipeline()</code>.
</details>

<details><summary><b>4. Why Docker?</b></summary><br>
It packages each component with its runtime dependencies, so frontend and backend can be built and run independently.
</details>

<details><summary><b>5. Why Docker Compose?</b></summary><br>
It defines the frontend, backend, MongoDB and Mongo Express in one file, with a shared network and a data volume.
</details>

<details><summary><b>6. How are images versioned?</b></summary><br>
With the Jenkins build number, so both images from one run share a tag.
</details>

<details><summary><b>7. How are Docker Hub credentials handled?</b></summary><br>
They are stored in Jenkins as <code>dockerhub-cred</code>, read with <code>withCredentials</code> and passed with <code>--password-stdin</code>.
</details>

<details><summary><b>8. What Docker issue did you face in Jenkins?</b></summary><br>
Jenkins could not find the Docker executable because its PATH differed from my terminal's. Starting it with the correct PATH fixed it.
</details>

<details><summary><b>9. Why ngrok?</b></summary><br>
GitHub cannot reach <code>localhost</code>. ngrok provides a public HTTPS URL that forwards to Jenkins on port 8080.
</details>

<details><summary><b>10. How do you validate a deployment?</b></summary><br>
With <code>curl -f</code> against the frontend and <code>/profile</code>, inside <code>retry(5)</code>. It proves the endpoints respond, not that every feature works.
</details>

<details><summary><b>11. What happens if the health check fails?</b></summary><br>
After five attempts the error reaches <code>catch</code>, the build is marked failed and the email is sent. Log archiving is skipped, which I would fix by moving it into <code>finally</code>.
</details>

<details><summary><b>12. How do you collect logs?</b></summary><br>
<code>docker logs</code> writes each container's output to a file, and <code>archiveArtifacts</code> stores the files with fingerprinting.
</details>

<details><summary><b>13. How are failures communicated?</b></summary><br>
The email is sent from <code>finally</code>, so it goes out on success or failure, with the status and a console log link.
</details>

<details><summary><b>14. Is this zero-downtime?</b></summary><br>
No. The old containers stop before the new ones start. Blue-green or rolling deployment would address this.
</details>

<details><summary><b>15. What would you improve?</b></summary><br>
Add tests and security scans, archive logs on failure, replace hardcoded names, use targeted cleanup, add rollback and reduce downtime.
</details>

<details><summary><b>16. What did you learn?</b></summary><br>
How Shared Libraries, webhooks, Docker and registries fit together, and how to troubleshoot PATH, image tag, authentication and availability problems.
</details>

<hr>

<div align="center">
  <p>
    <a href="https://github.com/12pavani/Profile_App">Application Repository</a> |
    <a href="https://github.com/12pavani/jenkins-gsl-profileApp">Jenkins Shared Library</a>
  </p>
  <a href="https://github.com/12pavani"><img src="https://img.shields.io/badge/GitHub-12pavani-181717?style=for-the-badge&logo=github" alt="GitHub profile"/></a>
</div>
