package entity.location;

import java.util.Objects;

/** Represents a page range inside a written work such as a book. */
public final class PageSpanLocation implements TriggerLocation {
  private final int startPage;
  private final int endPage;

  /**
   * Creates a validated page-range location.
   *
   * @param startPage starting page number (must be at least 1)
   * @param endPage ending page number (must be greater than or equal to {@code startPage})
   */
  public PageSpanLocation(int startPage, int endPage) {
    if (startPage < 1 || endPage < startPage) {
      throw new IllegalArgumentException("PageSpanLocation requires 1 <= startPage <= endPage.");
    }
    this.startPage = startPage;
    this.endPage = endPage;
  }

  /**
   * Returns the first page of the trigger span.
   *
   * @return start page number
   */
  public int getStartPage() {
    return startPage;
  }

  /**
   * Returns the last page of the trigger span.
   *
   * @return end page number
   */
  public int getEndPage() {
    return endPage;
  }

  @Override
  public boolean isSpecified() {
    return true;
  }

  @Override
  public int compareTo(TriggerLocation other) {
    Objects.requireNonNull(other, "other must not be null");
    if (!other.isSpecified()) {
      return -1; // specific locations always sort before untimed ones
    }
    if (!(other instanceof PageSpanLocation)) {
      throw new IllegalArgumentException(
          "Cannot compare PageSpanLocation with " + other.getClass().getSimpleName());
    }
    final PageSpanLocation that = (PageSpanLocation) other;
    final int byStart = Integer.compare(startPage, that.startPage);
    return byStart != 0 ? byStart : Integer.compare(endPage, that.endPage);
  }

  @Override
  public String formatLocation() {
    if (startPage == endPage) {
      return "p. " + startPage;
    }
    return "pp. " + startPage + "-" + endPage;
  }

  @Override
  public boolean equals(Object obj) {
    if (this == obj) {
      return true;
    }
    if (!(obj instanceof PageSpanLocation)) {
      return false;
    }
    final PageSpanLocation other = (PageSpanLocation) obj;
    return startPage == other.startPage && endPage == other.endPage;
  }

  @Override
  public int hashCode() {
    return Objects.hash(startPage, endPage);
  }
}
