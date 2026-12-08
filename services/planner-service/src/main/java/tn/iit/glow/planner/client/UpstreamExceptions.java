package tn.iit.glow.planner.client;

public final class UpstreamExceptions {
    private UpstreamExceptions() {}

    public static class Unavailable extends RuntimeException {
        private final String service;

        public Unavailable(String service, Throwable cause) {
            super(service + " service is unavailable", cause);
            this.service = service;
        }

        public String service() {
            return service;
        }
    }

    public static class Timeout extends RuntimeException {
        private final String service;

        public Timeout(String service, Throwable cause) {
            super(service + " service timed out", cause);
            this.service = service;
        }

        public String service() {
            return service;
        }
    }

    public static class ProfileNotFound extends RuntimeException {
        public ProfileNotFound(Long profileId) {
            super("Profile " + profileId + " was not found");
        }
    }

    public static class NoCandidateProducts extends RuntimeException {
        public NoCandidateProducts() {
            super("No catalog products match the requested criteria");
        }
    }
}
