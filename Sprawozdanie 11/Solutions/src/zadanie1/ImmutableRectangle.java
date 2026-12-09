package zadanie1;

import java.util.Locale;
import java.util.Objects;

public final class ImmutableRectangle implements Comparable<ImmutableRectangle> {
    private final double x;
    private final double y;
    private final double width;
    private final double height;

    private ImmutableRectangle(double x, double y, double width, double height) {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Wspolrzedne polozenia musza byc liczbami skonczonymi.");
        }
        if (!Double.isFinite(width) || !Double.isFinite(height) || width <= 0.0 || height <= 0.0) {
            throw new IllegalArgumentException("Wymiary prostokata musza byc dodatnie i skonczone.");
        }
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public static ImmutableRectangle of(double x, double y, double width, double height) {
        return new ImmutableRectangle(x, y, width, height);
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getWidth() {
        return width;
    }

    public double getHeight() {
        return height;
    }

    public double getArea() {
        return width * height;
    }

    public double getPerimeter() {
        return 2.0 * (width + height);
    }

    public ImmutableRectangle translate(double dx, double dy) {
        if (!Double.isFinite(dx) || !Double.isFinite(dy)) {
            throw new IllegalArgumentException("Wektor przesuniecia musi zawierac wartosci skonczone.");
        }
        if (dx == 0.0 && dy == 0.0) {
            return this;
        }
        return new ImmutableRectangle(x + dx, y + dy, width, height);
    }

    public ImmutableRectangle stretch(double factorX, double factorY) {
        if (!Double.isFinite(factorX) || !Double.isFinite(factorY) || factorX <= 0.0 || factorY <= 0.0) {
            throw new IllegalArgumentException("Wspolczynniki rozciagania musza byc dodatnie.");
        }
        if (factorX == 1.0 && factorY == 1.0) {
            return this;
        }
        return new ImmutableRectangle(x, y, width * factorX, height * factorY);
    }

    public ImmutableRectangle stretch(double uniformFactor) {
        return stretch(uniformFactor, uniformFactor);
    }

    public ImmutableRectangle rotate(int degrees) {
        if (degrees % 90 != 0) {
            throw new IllegalArgumentException(
                    "Dozwolony jest wylacznie obrot o wielokrotnosc 90 stopni, podano: " + degrees);
        }
        int quarterTurns = Math.floorMod(degrees / 90, 4);
        if (quarterTurns == 0 || quarterTurns == 2) {
            return this;
        }
        return new ImmutableRectangle(x, y, height, width);
    }

    @Override
    public int compareTo(ImmutableRectangle other) {
        return Double.compare(this.getArea(), other.getArea());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ImmutableRectangle)) {
            return false;
        }
        ImmutableRectangle other = (ImmutableRectangle) obj;
        return Double.compare(other.x, x) == 0
                && Double.compare(other.y, y) == 0
                && Double.compare(other.width, width) == 0
                && Double.compare(other.height, height) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, width, height);
    }

    @Override
    public String toString() {
        return String.format(Locale.US,
                "ImmutableRectangle[x=%.2f, y=%.2f, width=%.2f, height=%.2f, pole=%.2f]",
                x, y, width, height, getArea());
    }
}
