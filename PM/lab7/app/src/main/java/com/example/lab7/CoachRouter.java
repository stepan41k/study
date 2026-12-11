package com.example.lab7;

final class CoachRouter {
    interface Backend {
        CoachApi.Suggestion answer() throws CoachApi.Failure;
    }

    record Reply(CoachApi.Suggestion suggestion, boolean onDevice) {}

    static Reply ask(boolean online, boolean modelInstalled, Backend cloud, Backend local)
            throws CoachApi.Failure {
        if (online) {
            try {
                return new Reply(cloud.answer(), false);
            } catch (CoachApi.Failure failure) {
                if (!modelInstalled) throw failure;
            }
        }
        if (modelInstalled) return new Reply(local.answer(), true);
        throw new CoachApi.Failure("Нет интернета. Импортируйте Gemma в настройках для ответов на телефоне.");
    }

    private CoachRouter() {}
}
