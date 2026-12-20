package com.xixi.nocos.hook;

/** Process-local state. All times are monotonic milliseconds supplied by the hooks. */
final class GameBrightnessGuardState {
    static final long WINDOW_MS = 500, MAX_WINDOW_MS = 1000;
    private long revision;
    private boolean desired, sessionKnown, sessionEnabled, locked, unlocked, entryPending;
    private long firstRestore = -1, deadline = -1;
    static final class Request {
        final long revision;
        final Boolean lock;
        final boolean suppressed;
        Request(long r, Boolean l, boolean s) { revision=r; lock=l; suppressed=s; }
    }
    synchronized void setDesired(boolean enabled) { desired=enabled; }
    synchronized boolean configEnabled() { return sessionKnown ? sessionEnabled : desired; }
    /** Explicit process-local reset; also invalidates callbacks already in flight. */
    synchronized void reset() {
        revision++;
        desired=false; sessionKnown=false; sessionEnabled=false; locked=false; unlocked=false; entryPending=false;
        clearWindow();
    }
    private void clearWindow() { firstRestore=-1; deadline=-1; }
    private void expire(long now) { if (deadline >= 0 && now >= deadline) deadline=-1; }
    synchronized Request before(Boolean lock, long now) {
        expire(now);
        if (lock == null) return new Request(revision, null, false);
        if (lock.booleanValue()) {
            // Latch at entry, before calling the framework. Preference updates never split
            // a session's config/getter/constructor behavior from its eventual exit.
            revision++;
            if (!sessionKnown || (!locked && !entryPending)) sessionEnabled=desired;
            sessionKnown=true; entryPending=true;
            locked=false; unlocked=false; clearWindow();
        }
        return new Request(revision, lock,
                !lock.booleanValue() && sessionEnabled && unlocked && deadline > now);
    }
    synchronized void after(Request request, boolean success, long now) {
        expire(now);
        if (request == null || request.lock == null || request.suppressed || request.revision != revision) return;
        revision++; clearWindow();
        if (request.lock.booleanValue()) {
            entryPending=false;
            locked=success;
            unlocked=false;
        } else if (success) {
            // First false and unknown messages can never establish an exit window.
            unlocked=sessionKnown && sessionEnabled && (locked || unlocked);
            locked=false;
        }
        // Failed false calls preserve the confirmed lock so a later exit may retry.
    }
    synchronized long restoreBefore(long now) {
        expire(now);
        return sessionEnabled && unlocked ? revision : -1;
    }
    synchronized void restoreAfter(long token, boolean success, long now) {
        expire(now);
        if (!success || !sessionEnabled || !unlocked || token < 0 || token != revision) return;
        if (firstRestore < 0) firstRestore=now;
        deadline=Math.min(now + WINDOW_MS, firstRestore + MAX_WINDOW_MS);
    }
}
