
import com.pavani.pipeline.profileAppBuildDeployPipeline
import com.pavani.pipeline.profileAppKubernetesPipeline

def call() {
    echo '******** Starting Profile App Pipeline ********'
    echo "Job Name : ${env.JOB_NAME}"
    echo "Deployment Type : ${params.DEPLOYMENT_TYPE}"

    if (env.JOB_NAME.contains('DEV_Feature_BuildDeploy')) {

        if (params.DEPLOYMENT_TYPE == 'DOCKER') {
            echo 'Starting Docker Compose Deployment Pipeline'

            def BuildDeployPipelineObj = new profileAppBuildDeployPipeline()
            BuildDeployPipelineObj.BuildDeployPipeline()

        } else if (params.DEPLOYMENT_TYPE == 'KUBERNETES') {
            echo 'Starting Kubernetes Deployment Pipeline'

            def KubernetesPipelineObj = new profileAppKubernetesPipeline()
            KubernetesPipelineObj.KubernetesDeployPipeline()

        } else {
            error "Invalid Deployment Type: ${params.DEPLOYMENT_TYPE}"
        }

    } else {
        error "No matching pipeline found for Job: ${env.JOB_NAME}"
    }
}
