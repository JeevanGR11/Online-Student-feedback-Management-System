/**
 * Runtime environment configuration for static frontend deployments.
 * Overwritten during production static builds (build-prod.sh) with the deployed backend URL.
 */
window.SFMS_ENV = window.SFMS_ENV || {
  API_BASE_URL: "",
};
