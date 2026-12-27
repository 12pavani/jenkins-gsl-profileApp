package com.pavani.pipeline

def BuildDeployPipeline() {
    try {
        timeout(time: 20, unit: 'MINUTES') {
            timestamps {
                node {
                    def FRONTEND_IMAGE = 'profile-frontend'
                    def BACKEND_IMAGE = 'profile-backend'
                    // Docker Hub user for tagging/pushing images
                    def DOCKER_USER = 'vislavathpavani5123'

                    def FRONTEND_URL = 'http://localhost:3000'
                    def BACKEND_URL = 'http://localhost:8000/profile'

                    def FRONTEND_CONTAINER = 'profileapp_dev_feature_builddeploy-profile-frontend-1'
                    def BACKEND_CONTAINER = 'profileapp_dev_feature_builddeploy-profile-backend-1'

                    currentBuild.displayName = "Build-${BUILD_NUMBER}"

                    stage('Cleanup') {
                        echo '******** Entering cleanup stage ********'

                        deleteDir()

                        echo '******** Exiting cleanup stage ********'
                    }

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

                    stage('Git Information') {
                        echo '******** Entering Git Information stage ********'

                        sh '''
                            echo "Branch      : $(git branch --show-current)"
                            echo "Commit ID   : $(git rev-parse HEAD)"
                            echo "Commit Msg  : $(git log -1 --pretty=%B)"
                            echo "Commit By   : $(git log -1 --pretty=%an)"
                        '''

                        echo '******** Exiting Git Information stage ********'
                    }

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

                    stage('Build Frontend') {
                        echo '******** Entering Build Frontend stage ********'

                        sh " docker build -t ${FRONTEND_IMAGE}:${BUILD_NUMBER} frontend "

                        echo '******** Exiting Build Frontend stage ********'
                    }

                    stage('Build Backend') {
                        echo '******** Entering Build Backend stage ********'

                        sh "docker build -t ${BACKEND_IMAGE}:${BUILD_NUMBER} backend"

                        echo '******** Exiting Build Backend stage ********'
                    }

                    stage('Verify images') {
                        echo '******** Entering Verify images stage ********'

                        sh 'docker images | grep "profile"'

                        echo '******** Exiting Verify images stage ********'
                    }

                    stage('Tag Images') {
                        echo '******** Entering Tag Images stage ********'

                        sh """
                        # Tag frontend image
                        docker tag ${FRONTEND_IMAGE}:${BUILD_NUMBER} ${DOCKER_USER}/${FRONTEND_IMAGE}:${BUILD_NUMBER}

                        # Tag backend image
                        docker tag ${BACKEND_IMAGE}:${BUILD_NUMBER} ${DOCKER_USER}/${BACKEND_IMAGE}:${BUILD_NUMBER}
                        """

                        echo '******** Exiting Tag Images stage ********'
                    }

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

                    stage('Push Images') {
                        echo '******** Entering Push Images stage ********'

                        sh """
                            # Push frontend image
                            docker push ${DOCKER_USER}/${FRONTEND_IMAGE}:${BUILD_NUMBER}

                            # Push backend image
                            docker push ${DOCKER_USER}/${BACKEND_IMAGE}:${BUILD_NUMBER}
                        """

                        echo '******** Exiting Push Images stage ********'
                    }

                    stage('Docker Compose') {
                        echo '******** Entering Docker Compose stage ********'

                        sh """
                        export BUILD_NUMBER=${BUILD_NUMBER}
                        docker compose down || true
                        docker compose -f docker-compose.yaml up -d
                    """

                        echo '******** Exiting Docker Compose stage ********'
                    }

                    stage('Health Check') {
                        echo '******** Entering Health Check stage ********'

                        // Try the code up to 5 times if it fails
                        retry(5) {
                            // pause execution for 5 seconds
                            sleep(5)
                            sh """
                                # list running containers
                                docker ps --filter "name=profileapp_dev_feature_builddeploy"
                                #frontend url
                                # -f is fail silently
                                curl -f ${FRONTEND_URL}
                                #backend url
                                curl -f ${BACKEND_URL}
                            """
                        }

                        echo '******** Exiting Health Check stage ********'
                    }

                    stage('Archive Docker Logs') {
                        echo '******** Entering Archive Docker Logs stage ********'

                        sh """
                            docker logs ${FRONTEND_CONTAINER} > frontend.log 2>&1 || true
                            docker logs ${BACKEND_CONTAINER} > backend.log 2>&1 || true
                        """
                        archiveArtifacts artifacts: '*.log', fingerprint: true

                        echo '******** Exiting Archive Docker Logs stage ********'
                    }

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
        throw e
    } finally {
        stage('Email Notification') {
            echo '******** Entering Email Notification stage ********'

            def status = currentBuild.currentResult
            def passed = status == 'SUCCESS'
            def color = passed ? '#16a34a' : '#dc2626'
            def buildUrl = env.BUILD_URL ?: ''

            // escape text before putting it in HTML ($ too, or emailext reads it as a token)
            def safe = { text ->
                text.toString().replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;').replace('$', '&#36;')
            }

            // only has data when there are new commits since the last build
            def commitId = 'N/A'
            def author = 'N/A'
            def message = 'N/A'
            for (changeSet in currentBuild.changeSets) {
                for (commit in changeSet.items) {
                    commitId = commit.commitId
                    author = commit.author.fullName
                    message = commit.msg
                }
            }
            def shortId = commitId.take(7)

            def causes = currentBuild.getBuildCauses()
            def triggeredBy = causes ? causes[0].shortDescription : 'N/A'
            def duration = currentBuild.durationString.replace(' and counting', '')

            def row = { label, value ->
                "<tr><td width='35%' valign='top' style='padding:8px 0;border-bottom:1px solid #e5e7eb;color:#6b7280;'>${label}</td>" +
        "<td style='padding:8px 0;border-bottom:1px solid #e5e7eb;word-break:break-word;'>${value}</td></tr>"
            }
            def button = { label, url, bg ->
                "<table width='100%' cellpadding='0' cellspacing='0' style='margin-top:8px;'><tr><td align='center' bgcolor='${bg}' style='border-radius:6px;'>" +
        "<a href='${url}' style='display:block;padding:12px;color:#ffffff;font-weight:bold;text-decoration:none;'>${label}</a></td></tr></table>"
            }

            def details = ''
            if (passed) {
                details += row('Frontend image', "vislavathpavani5123/profile-frontend:${env.BUILD_NUMBER}")
                details += row('Backend image', "vislavathpavani5123/profile-backend:${env.BUILD_NUMBER}")
                details += row('Frontend URL', "<a href='http://localhost:3000'>http://localhost:3000</a>")
                details += row('Backend URL', "<a href='http://localhost:8000/profile'>http://localhost:8000/profile</a>")
                details += row('Health check', 'Passed')
                details += row('Logs', "<a href='${buildUrl}artifact/'>View archived logs</a>")
            }
            details += row('Branch', 'main')
            details += row('Commit ID', commitId == 'N/A' ? 'N/A' : "${shortId}<br><span style='font-size:11px;'>${commitId}</span>")
            details += row('Author', safe(author))
            details += row('Commit message', safe(message))
            details += row('Triggered by', safe(triggeredBy))

            def failureBox = passed ? '' : """
        <div style="background-color:#fef2f2;border:1px solid #fecaca;padding:14px;margin-bottom:16px;">
            <b style="color:#dc2626;">The build did not pass.</b><br>
            Open the console log and look for the first error to find the failed stage.
        </div>
    """

            def buttons = button('View Console Log', "${buildUrl}console", passed ? '#374151' : '#dc2626') +
                  button('Open Build', buildUrl, '#2563eb')
            if (passed) {
                buttons += button('Open App', 'http://localhost:3000', '#16a34a')
            }

            emailext(
        subject: "[${status}] Profile App | Build #${env.BUILD_NUMBER} | ${passed ? 'main' : 'Check console log'}",
        mimeType: 'text/html',
        to: 'vislavathpavani5123@gmail.com',
        body: """
        <html>
        <body style="margin:0;padding:16px 8px;background-color:#f3f4f6;font-family:Arial,sans-serif;">
            <table align="center" width="100%" cellpadding="0" cellspacing="0" style="max-width:600px;background-color:#ffffff;">
                <tr>
                    <td bgcolor="${color}" style="padding:22px;color:#ffffff;">
                        <b>${status}</b>
                        <div style="font-size:21px;font-weight:bold;padding-top:8px;">${safe(env.JOB_NAME)}</div>
                        <div>Build #${env.BUILD_NUMBER} | ${duration}</div>
                    </td>
                </tr>
                <tr>
                    <td style="padding:20px;font-size:13px;color:#111827;">
                        ${failureBox}
                        <table width="100%" cellpadding="0" cellspacing="0" style="font-size:13px;">${details}</table>
                        <div style="padding-top:12px;">${buttons}</div>
                    </td>
                </tr>
                <tr>
                    <td align="center" style="padding:12px;font-size:11px;color:#9ca3af;">Automated Jenkins notification</td>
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
