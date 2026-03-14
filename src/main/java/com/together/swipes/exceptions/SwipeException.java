package com.together.swipes.exceptions;

public class SwipeException {

    public static class AlreadySwiped extends RuntimeException {
        public AlreadySwiped(Long ideaId) {
            super("Already swiped ideaId: " + ideaId);
        }
    }
}