package foundustry.world.combat;

public class Projectile {
    public float x; /* Current projectile X */
    public float y; /* Current projectile Y */
    public float prevX; /* Previous projectile X for collision */
    public float prevY; /* Previous projectile Y for collision */
    public float velocityX; /* Velocity X in pixels per second */
    public float velocityY; /* Velocity Y in pixels per second */
    public float time; /* Elapsed lifetime in seconds */
    public float lifetime; /* Total lifetime in seconds */

    public Projectile(
            float x,
            float y,
            float velocityX,
            float velocityY,
            float lifetime
    ) {
        this.x = x;
        this.y = y;
        this.prevX = x;
        this.prevY = y;
        this.velocityX = velocityX;
        this.velocityY = velocityY;
        this.lifetime = lifetime;
    }
}
