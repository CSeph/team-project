package data_access.supabase;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Flow;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Verifies streamed byte accounting without an HTTP server or actual account credentials. */
class BoundedResponseBodySubscriberTest {
  /**
   * Scenario: a multibyte character split across callbacks must decode at the exact byte limit.
   *
   * <ul>
   *   <li>Input: the three UTF-8 bytes for a two-character string and a three-byte budget.
   *   <li>Action: delivers the character's bytes separately, then completes the response.
   *   <li>Output: the original string is decoded and its subscription remains uncancelled.
   * </ul>
   */
  @Test
  void splitUtf8CharactersDecodeAtTheExactByteLimit() {
    final BoundedResponseBodySubscriber subscriber = new BoundedResponseBodySubscriber(3);
    final RecordingSubscription upstream = new RecordingSubscription();
    subscriber.onSubscribe(upstream);

    subscriber.onNext(List.of(ByteBuffer.wrap(new byte[] {(byte) 0xc3})));
    subscriber.onNext(List.of(ByteBuffer.wrap(new byte[] {(byte) 0xa9, '!'})));
    subscriber.onComplete();

    assertEquals("é!", subscriber.getBody().toCompletableFuture().join());
    assertFalse(upstream.cancelled);
    assertTrue(upstream.requested > 0);
  }

  /**
   * Scenario: one byte beyond the accepted limit must fail before a larger string is accumulated.
   *
   * <ul>
   *   <li>Input: three accepted bytes followed by one extra byte.
   *   <li>Action: delivers both callbacks and a late completion event.
   *   <li>Output: upstream is cancelled and the response remains failed with IOException.
   * </ul>
   */
  @Test
  void oneExtraByteCancelsTheResponseAndCannotBecomeSuccessfulCompletion() {
    final BoundedResponseBodySubscriber subscriber = new BoundedResponseBodySubscriber(3);
    final RecordingSubscription upstream = new RecordingSubscription();
    subscriber.onSubscribe(upstream);
    subscriber.onNext(List.of(bytes("abc")));

    subscriber.onNext(List.of(bytes("!")));
    subscriber.onComplete();

    assertTrue(upstream.cancelled);
    final CompletionException failure =
        assertThrows(
            CompletionException.class, () -> subscriber.getBody().toCompletableFuture().join());
    assertTrue(failure.getCause() instanceof IOException);
    assertEquals("Supabase response exceeds the supported size.", failure.getCause().getMessage());
  }

  /**
   * Scenario: a publisher can deliver several buffers within one callback.
   *
   * <ul>
   *   <li>Input: two buffers totaling five bytes and a four-byte budget.
   *   <li>Action: sends both buffers together.
   *   <li>Output: their combined byte count cancels the response with IOException.
   * </ul>
   */
  @Test
  void multipleBuffersWithinOneCallbackShareTheSameByteBudget() {
    final BoundedResponseBodySubscriber subscriber = new BoundedResponseBodySubscriber(4);
    final RecordingSubscription upstream = new RecordingSubscription();
    subscriber.onSubscribe(upstream);

    subscriber.onNext(List.of(bytes("12"), bytes("345")));

    assertTrue(upstream.cancelled);
    final CompletionException failure =
        assertThrows(
            CompletionException.class, () -> subscriber.getBody().toCompletableFuture().join());
    assertTrue(failure.getCause() instanceof IOException);
  }

  /**
   * Scenario: a connection failure after accepted data must keep its original typed cause.
   *
   * <ul>
   *   <li>Input: accepted bytes followed by a synthetic IOException.
   *   <li>Action: sends the failure and then a late completion callback.
   *   <li>Output: the original exception reaches the caller instead of partial response text.
   * </ul>
   */
  @Test
  void upstreamFailurePreservesItsCauseAndRejectsLateSuccessfulCompletion() {
    final BoundedResponseBodySubscriber subscriber = new BoundedResponseBodySubscriber(8);
    subscriber.onSubscribe(new RecordingSubscription());
    subscriber.onNext(List.of(bytes("abc")));
    final IOException interrupted = new IOException("Synthetic connection failure.");

    subscriber.onError(interrupted);
    subscriber.onComplete();

    final CompletionException failure =
        assertThrows(
            CompletionException.class, () -> subscriber.getBody().toCompletableFuture().join());
    assertSame(interrupted, failure.getCause());
  }

  /**
   * Scenario: a duplicate subscription must not replace the response's original source.
   *
   * <ul>
   *   <li>Input: one registered HTTP subscription and a second subscription.
   *   <li>Action: registers the duplicate, sends an empty response, and completes.
   *   <li>Output: only the duplicate is cancelled and the original response completes normally.
   * </ul>
   */
  @Test
  void duplicateSubscriptionsAreCancelledWithoutInterruptingTheOriginalResponse() {
    final BoundedResponseBodySubscriber subscriber = new BoundedResponseBodySubscriber(1);
    final RecordingSubscription original = new RecordingSubscription();
    final RecordingSubscription duplicate = new RecordingSubscription();
    subscriber.onSubscribe(original);

    subscriber.onSubscribe(duplicate);
    subscriber.onComplete();

    assertTrue(duplicate.cancelled);
    assertFalse(original.cancelled);
    assertEquals("", subscriber.getBody().toCompletableFuture().join());
  }

  /**
   * Scenario: a nonpositive budget would prevent every response from being meaningful.
   *
   * <ul>
   *   <li>Input: a zero or negative byte limit supplied by composition.
   *   <li>Action: attempts to construct the subscriber.
   *   <li>Output: configuration fails immediately before any HTTP subscription starts.
   * </ul>
   *
   * @param limit invalid byte budget
   */
  @ParameterizedTest
  @ValueSource(ints = {0, -1})
  void nonpositiveResponseBudgetsAreRejected(int limit) {
    assertThrows(IllegalArgumentException.class, () -> new BoundedResponseBodySubscriber(limit));
  }

  private static ByteBuffer bytes(String value) {
    return ByteBuffer.wrap(value.getBytes(StandardCharsets.UTF_8));
  }

  private static final class RecordingSubscription implements Flow.Subscription {
    private boolean cancelled;
    private long requested;

    @Override
    public void request(long count) {
      requested = count;
    }

    @Override
    public void cancel() {
      cancelled = true;
    }
  }
}
