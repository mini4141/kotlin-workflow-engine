# Sourced by the cloud scripts: pins the profile and region.
export AWS_PROFILE=kotlin-workflow-engine-deployer
export AWS_REGION=ap-southeast-2
export AWS_DEFAULT_REGION=ap-southeast-2
mkdir -p .local
export KUBECONFIG="$(cygpath -w "$PWD/.local/kubeconfig")"
export MSYS_NO_PATHCONV=1
