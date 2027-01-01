
package com.pavani.pipeline

def BuildDeployPipeline() {

    def FRONTEND_IMAGE = 'profile-frontend'
    def BACKEND_IMAGE = 'profile-backend'
    def DOCKER_USER = 'vislavathpavani5123'

    def FRONTEND_URL = 'http://localhost:3000'
    def BACKEND_URL = 'http://localhost:8000/profile'

    def FRONTEND_CONTAINER = 'profileapp_dev_feature_builddeploy-profile-frontend-1'
    def BACKEND_CONTAINER = 'profileapp_dev_feature_builddeploy-profile-backend-1'

    def commitId = 'N/A'
    def author = 'N/A'
    def message = 'N/A'

    def frontendHealthCheck = 'Not completed'
    def backendHealthCheck = 'Not completed'

    def activeStage = 'Pipeline initialization'
    def failedStage = 'N/A'
    def failureReason = 'N/A'

    try {
        timeout(time: 20, unit: 'MINUTES') {
            timestamps {
                node {
                    currentBuild.displayName = "Build-${BUILD_NUMBER}"

                    activeStage = 'Cleanup'
                    stage('Cleanup') {
                        echo '******** Entering cleanup stage ********'

                        deleteDir()

                        echo '******** Exiting cleanup stage ********'
                    }

                    activeStage = 'Check Docker'
                    stage('Check Docker') {
                        echo '******** Entering Check Docker stage ********'

                        sh '''
                            docker info >/dev/null 2>&1 || {
                                echo "Docker is NOT running. Please start Docker Desktop."
                                exit 1
                            }
                        '''

                        echo '******** Exiting Check Docker stage ********'
                    }

                    activeStage = 'Checkout'
                    stage('Checkout') {
                        echo '******** Entering Checkout stage ********'

                        checkout([
                            $class: 'GitSCM',
                            branches: [[name: '*/main']],
                            userRemoteConfigs: [[
                                url: 'https://github.com/12pavani/Profile_App.git',
                                credentialsId: 'github-cred'
                            ]]
                        ])

                        echo '******** Exiting Checkout stage ********'
                    }

                    activeStage = 'Git Information'
                    stage('Git Information') {
                        echo '******** Entering Git Information stage ********'

                        commitId = sh(
                            script: 'git rev-parse HEAD',
                            returnStdout: true
                        ).trim()

                        author = sh(
                            script: 'git log -1 --pretty=%an',
                            returnStdout: true
                        ).trim()

                        message = sh(
                            script: 'git log -1 --pretty=%B',
                            returnStdout: true
                        ).trim()

                        echo """
                            Branch      : main
                            Commit ID   : ${commitId}
                            Commit Msg  : ${message}
                            Commit By   : ${author}
                        """

                        echo '******** Exiting Git Information stage ********'
                    }

                    activeStage = 'Build Information'
                    stage('Build Information') {
                        echo '******** Entering Build Information stage ********'

                        echo """
                            Job Name      : ${env.JOB_NAME}
                            Build Number  : ${env.BUILD_NUMBER}
                            Build URL     : ${env.BUILD_URL}
                            Node Name     : ${env.NODE_NAME}
                            Workspace     : ${env.WORKSPACE}
                        """

                        echo '******** Exiting Build Information stage ********'
                    }

                    activeStage = 'Build Frontend'
                    stage('Build Frontend') {
                        echo '******** Entering Build Frontend stage ********'

                        sh "docker build -t ${FRONTEND_IMAGE}:${BUILD_NUMBER} frontend"

                        echo '******** Exiting Build Frontend stage ********'
                    }

                    activeStage = 'Build Backend'
                    stage('Build Backend') {
                        echo '******** Entering Build Backend stage ********'

                        sh "docker build -t ${BACKEND_IMAGE}:${BUILD_NUMBER} backend"

                        echo '******** Exiting Build Backend stage ********'
                    }

                    activeStage = 'Verify Images'
                    stage('Verify Images') {
                        echo '******** Entering Verify Images stage ********'

                        sh 'docker images | grep "profile"'

                        echo '******** Exiting Verify Images stage ********'
                    }

                    activeStage = 'Tag Images'
                    stage('Tag Images') {
                        echo '******** Entering Tag Images stage ********'

                        sh """
                            docker tag ${FRONTEND_IMAGE}:${BUILD_NUMBER} ${DOCKER_USER}/${FRONTEND_IMAGE}:${BUILD_NUMBER}

                            docker tag ${BACKEND_IMAGE}:${BUILD_NUMBER} ${DOCKER_USER}/${BACKEND_IMAGE}:${BUILD_NUMBER}
                        """

                        echo '******** Exiting Tag Images stage ********'
                    }

                    activeStage = 'Docker Login'
                    stage('Docker Login') {
                        echo '******** Entering Docker Login stage ********'

                        withCredentials([
                            usernamePassword(
                                credentialsId: 'dockerhub-cred',
                                usernameVariable: 'USERNAME',
                                passwordVariable: 'PASSWORD'
                            )
                        ]) {
                            sh '''
                                echo "$PASSWORD" | docker login \
                                    -u "$USERNAME" \
                                    --password-stdin
                            '''
                        }

                        echo '******** Exiting Docker Login stage ********'
                    }

                    activeStage = 'Push Images'
                    stage('Push Images') {
                        echo '******** Entering Push Images stage ********'

                        sh """
                            docker push ${DOCKER_USER}/${FRONTEND_IMAGE}:${BUILD_NUMBER}

                            docker push ${DOCKER_USER}/${BACKEND_IMAGE}:${BUILD_NUMBER}
                        """

                        echo '******** Exiting Push Images stage ********'
                    }

                    activeStage = 'Docker Compose'
                    stage('Docker Compose') {
                        echo '******** Entering Docker Compose stage ********'

                        sh """
                            export BUILD_NUMBER=${BUILD_NUMBER}
                            docker compose down || true
                            docker compose -f docker-compose.yaml up -d
                        """

                        echo '******** Exiting Docker Compose stage ********'
                    }

                    activeStage = 'Health Check'
                    stage('Health Check') {
                        echo '******** Entering Health Check stage ********'

                        retry(5) {
                            sleep(5)

                            sh """
                                docker ps --filter "name=profileapp_dev_feature_builddeploy"

                                curl -f ${FRONTEND_URL}
                            """

                            frontendHealthCheck = 'Passed'

                            sh """
                                curl -f ${BACKEND_URL}
                            """

                            backendHealthCheck = 'Passed'
                        }

                        echo '******** Frontend and Backend health checks passed ********'

                        echo '******** Exiting Health Check stage ********'
                    }

                    activeStage = 'Archive Docker Logs'
                    stage('Archive Docker Logs') {
                        echo '******** Entering Archive Docker Logs stage ********'

                        sh """
                            docker logs ${FRONTEND_CONTAINER} > frontend.log 2>&1 || true
                            docker logs ${BACKEND_CONTAINER} > backend.log 2>&1 || true
                        """

                        archiveArtifacts artifacts: '*.log', fingerprint: true

                        echo '******** Exiting Archive Docker Logs stage ********'
                    }

                    activeStage = 'Docker Cleanup'
                    stage('Docker Cleanup') {
                        echo '******** Entering Docker Cleanup stage ********'

                        sh 'docker image prune -a -f'

                        echo '******** Exiting Docker Cleanup stage ********'
                    }
                }
            }
        }
    } catch (Exception e) {
        currentBuild.result = 'FAILURE'
        failedStage = activeStage
        failureReason = e.getMessage() ?: 'Unknown error'
        throw e
    } finally {
        stage('Email Notification') {
            echo '******** Entering Email Notification stage ********'

            def status = currentBuild.currentResult
            def passed = status == 'SUCCESS'
            def color = passed ? '#16a34a' : '#dc2626'
            def buildUrl = env.BUILD_URL ?: ''
            def duration = currentBuild.durationString.replace(' and counting', '')

            // Escape text before putting it in HTML
            def safe = { text ->
                (text == null ? 'N/A' : text.toString())
                    .replace('&', '&amp;')
                    .replace('<', '&lt;')
                    .replace('>', '&gt;')
                    .replace('$', '&#36;')
            }

            def shortId = commitId == 'N/A' ? 'N/A' : commitId.take(7)

            def causes = currentBuild.getBuildCauses()
            def triggeredBy = causes ? causes[0].shortDescription : 'N/A'

            def row = { label, value ->
                "<tr><td width='35%' valign='top' style='padding:8px 0;border-bottom:1px solid #e5e7eb;color:#6b7280;'>${label}</td>" +
                "<td style='padding:8px 0;border-bottom:1px solid #e5e7eb;word-break:break-word;'>${value}</td></tr>"
            }

            def button = { label, url, bg ->
                "<table width='100%' cellpadding='0' cellspacing='0' style='margin-top:8px;'><tr><td align='center' bgcolor='${bg}' style='border-radius:6px;'>" +
                "<a href='${url}' style='display:block;padding:12px;color:#ffffff;font-weight:bold;text-decoration:none;'>${label}</a></td></tr></table>"
            }

            def details = ''

            // Build Information
            details += row('Job Name', safe(env.JOB_NAME))
            details += row('Build Number', safe(env.BUILD_NUMBER))
            details += row('Build Status', safe(status))
            details += row('Build Duration', safe(duration))
            details += row('Deployment Type', 'Docker')

            // Docker Image Information
            details += row('Docker Hub', safe(DOCKER_USER))
            details += row('Frontend Image', "${safe(DOCKER_USER)}/profile-frontend:${safe(env.BUILD_NUMBER)}")
            details += row('Backend Image', "${safe(DOCKER_USER)}/profile-backend:${safe(env.BUILD_NUMBER)}")

            // Docker Deployment Information
            details += row('Frontend Container', safe(FRONTEND_CONTAINER))
            details += row('Backend Container', safe(BACKEND_CONTAINER))
            details += row('Frontend URL', "<a href='${FRONTEND_URL}'>${FRONTEND_URL}</a>")
            details += row('Backend URL', "<a href='${BACKEND_URL}'>${BACKEND_URL}</a>")

            // Health Check Information
            details += row('Frontend Health Check', safe(frontendHealthCheck))
            details += row('Backend Health Check', safe(backendHealthCheck))

            // Git Information
            details += row('Branch', 'main')
            details += row(
                'Commit ID',
                commitId == 'N/A' ? 'N/A' : "${shortId}<br><span style='font-size:11px;'>${safe(commitId)}</span>"
            )
            details += row('Author', safe(author))
            details += row('Commit Message', safe(message))

            // Jenkins Information
            details += row('Triggered By', safe(triggeredBy))
            details += row('Node Name', safe(env.NODE_NAME ?: 'N/A'))

            // Archived Logs
            if (passed) {
                details += row('Archived Logs', "<a href='${buildUrl}artifact/'>View archived logs</a>")
            }

            // Failure Information
            def failureBox = passed ? '' : """
                <div style="background-color:#fef2f2;border:1px solid #fecaca;padding:14px;margin-bottom:16px;">
                    <b style="color:#dc2626;">The Docker pipeline did not complete successfully.</b><br><br>
                    <b>Failed Stage:</b> ${safe(failedStage)}<br>
                    <b>Error:</b> ${safe(failureReason)}<br><br>
                    Open the Jenkins console log for complete error details.
                </div>
            """

            def buttons = button(
                'View Console Log',
                "${buildUrl}console",
                passed ? '#374151' : '#dc2626'
            ) +
            button(
                'Open Build',
                buildUrl,
                '#2563eb'
            )

            if (passed) {
                buttons += button(
                    'Open Application',
                    FRONTEND_URL,
                    '#16a34a'
                )
            }

            emailext(
                subject: "[${status}] Profile App | Docker | Build #${env.BUILD_NUMBER}",
                mimeType: 'text/html',
                to: 'vislavathpavani5123@gmail.com',
                body: """
                <html>
                <body style="margin:0;padding:16px 8px;background-color:#f3f4f6;font-family:Arial,sans-serif;">
                    <table align="center" width="100%" cellpadding="0" cellspacing="0" style="max-width:600px;background-color:#ffffff;">

                        <tr>
                            <td bgcolor="${color}" style="padding:22px;color:#ffffff;">
                                <b>${safe(status)}</b>
                                <div style="font-size:21px;font-weight:bold;padding-top:8px;">Profile App - Docker Deployment</div>
                                <div>${safe(env.JOB_NAME)}</div>
                                <div>Build #${safe(env.BUILD_NUMBER)} | ${safe(duration)}</div>
                            </td>
                        </tr>

                        <tr>
                            <td style="padding:20px;font-size:13px;color:#111827;">

                                ${failureBox}

                                <div style="font-size:16px;font-weight:bold;padding-bottom:10px;">
                                    Build and Deployment Details
                                </div>

                                <table width="100%" cellpadding="0" cellspacing="0" style="font-size:13px;">
                                    ${details}
                                </table>

                                <div style="padding-top:12px;">
                                    ${buttons}
                                </div>

                            </td>
                        </tr>

                        <tr>
                            <td align="center" style="padding:12px;font-size:11px;color:#9ca3af;">
                                Automated Jenkins notification | Profile App CI/CD Pipeline
                            </td>
                        </tr>

                    </table>
                </body>
                </html>
                """
            )

            echo '******** Exiting Email Notification stage ********'
        }
    }
}
