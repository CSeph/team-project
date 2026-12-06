package data_access.supabase;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;

/**
 * Bounds a Supabase response before the JDK text subscriber accumulates its buffers.
 *
 * <ul>
 *   <li>Input: response buffers supplied by the HTTP client.
 *   <li>Action: counts received bytes and cancels a response that exceeds its configured limit.
 *   <li>Output: UTF-8 text or an IOException reaches the existing data-access failure handling.
 * </ul>
 *
 * <p>SOLID: OCP adds a byte limit without changing the JDK subscriber. Pattern: Decorator.
 */
final class BoundedResponseBodySubscriber implements HttpResponse.BodySubscriber<String> {
  private final HttpResponse.BodySubscriber<String> delegate =
      HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8);
  private final int maximumBytes;
  private Flow.Subscription subscription;
  private int received;
  private boolean finished;

  /**
   * Accepts a positive byte budget from the Supabase transport and prepares bounded decoding.
   *
   * @param maximumBytes maximum response bytes accepted before text accumulation
   */
  BoundedResponseBodySubscriber(int maximumBytes) {
    if (maximumBytes <= 0) {
      throw new IllegalArgumentException("A positive response byte limit is required.");
    }
    this.maximumBytes = maximumBytes;
  }

  /** Returns the delegated text or failure stage to the HTTP response pipeline. */
  @Override
  public CompletionStage<String> getBody() {
    return delegate.getBody();
  }

  /**
   * Registers the HTTP client's subscription and rejects duplicate subscriptions.
   *
   * @param upstream subscription supplying response buffers
   */
  @Override
  public void onSubscribe(Flow.Subscription upstream) {
    Objects.requireNonNull(upstream);
    if (subscription != null || finished) {
      upstream.cancel();
      return;
    }
    subscription = upstream;
    delegate.onSubscribe(upstream);
  }

  /**
   * Checks every incoming buffer before forwarding accepted bytes to the UTF-8 subscriber.
   *
   * @param buffers buffers received in the current HTTP callback
   */
  @Override
  public void onNext(List<ByteBuffer> buffers) {
    if (finished) {
      return;
    }
    for (ByteBuffer buffer : buffers) {
      if (buffer.remaining() > maximumBytes - received) {
        finished = true;
        subscription.cancel();
        delegate.onError(new IOException("Supabase response exceeds the supported size."));
        return;
      }
      received += buffer.remaining();
    }
    delegate.onNext(buffers);
  }

  /**
   * Preserves the first HTTP failure for the caller and ignores later terminal callbacks.
   *
   * @param exception transport failure supplied by the HTTP client
   */
  @Override
  public void onError(Throwable exception) {
    if (!finished) {
      finished = true;
      delegate.onError(exception);
    }
  }

  /** Completes accepted HTTP buffers as text without overriding an earlier size or I/O failure. */
  @Override
  public void onComplete() {
    if (!finished) {
      finished = true;
      delegate.onComplete();
    }
  }
}
