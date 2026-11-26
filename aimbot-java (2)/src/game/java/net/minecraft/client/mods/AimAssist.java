package net.minecraft.client.mods;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;

/**
 * Aimbot (mira automatica) para mobs e jogadores.
 *
 * Liga/desliga:
 *   F9  = LIGAR     F10 = DESLIGAR      (o menu da pagina envia essas teclas; tambem funcionam direto no teclado)
 *
 * Como mira: a cada quadro, escolhe o alvo vivo mais proximo da mira (dentro do campo e do alcance,
 * com linha de visao) e gira a camera suavemente ate ele.
 *
 * Por padrao so mira enquanto voce SEGURA o botao de ataque (esquerdo). Mude ONLY_WHILE_ATTACKING
 * para false para mirar o tempo todo.
 *
 * Uso: singleplayer / servidor proprio. Em servidores de terceiros e cheat.
 */
public class AimAssist {

	/** F9 / F10 (codigos do Eaglercraft = LWJGL: 0x43 e 0x44) */
	public static final int KEY_ON = 0x43;
	public static final int KEY_OFF = 0x44;
	/** F7 diminui o FOV em 5 graus, F8 aumenta (o menu usa essas teclas para ajustar) */
	public static final int KEY_FOV_DOWN = 0x41;
	public static final int KEY_FOV_UP = 0x42;

	public static boolean enabled = false;

	// ---- configuracao ----
	public static boolean ONLY_WHILE_ATTACKING = true;
	public static boolean TARGET_PLAYERS = true;
	public static boolean TARGET_MOBS = true;
	public static boolean NEED_LINE_OF_SIGHT = true;
	/** alcance em blocos */
	public static double RANGE = 6.0D;
	/** campo de visao: so mira alvos a ate esse angulo (graus) da sua mira */
	public static float FOV = 30.0F;
	/** fracao do angulo restante corrigida por quadro (0..1). Menor = mais suave/humano */
	public static float SMOOTHING = 0.35F;
	/** limite de graus girados por quadro */
	public static float MAX_STEP = 18.0F;

	/** Chamado para cada evento de teclado (em Keyboard.next), em qualquer tela. */
	public static void onKeyEvent(int key, boolean pressed) {
		if (!pressed) {
			return;
		}
		Freelook.onKeyEvent(key, pressed);
		if (key == KEY_FOV_DOWN) {
			FOV = Math.max(5.0F, FOV - 5.0F);
			return;
		}
		if (key == KEY_FOV_UP) {
			FOV = Math.min(90.0F, FOV + 5.0F);
			return;
		}
		if (key == KEY_ON && !enabled) {
			setEnabled(true);
		} else if (key == KEY_OFF && enabled) {
			setEnabled(false);
		}
	}

	public static void setEnabled(boolean on) {
		enabled = on;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc != null && mc.thePlayer != null && mc.ingameGUI != null) {
			mc.ingameGUI.getChatGUI().printChatMessage(new ChatComponentText("§b[Aimbot] §f"
					+ (on ? (ONLY_WHILE_ATTACKING ? "ON (segure o botao esquerdo para mirar)" : "ON") : "OFF")));
		}
	}

	/** Chamado uma vez por quadro, logo depois do giro normal do mouse (EntityRenderer). */
	public static void onFrame(Minecraft mc) {
		if (!enabled || mc.thePlayer == null || mc.theWorld == null || mc.currentScreen != null
				|| !mc.inGameHasFocus) {
			return;
		}
		if (ONLY_WHILE_ATTACKING && !mc.gameSettings.keyBindAttack.isKeyDown()) {
			return;
		}
		EntityLivingBase target = findTarget(mc);
		if (target == null) {
			return;
		}

		EntityPlayer me = mc.thePlayer;
		double dx = target.posX - me.posX;
		double dz = target.posZ - me.posZ;
		double dy = (target.posY + target.height * 0.8D) - (me.posY + me.getEyeHeight());
		double horiz = Math.sqrt(dx * dx + dz * dz);

		float wantYaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
		float wantPitch = (float) (-(Math.atan2(dy, horiz) * 180.0D / Math.PI));

		float dYaw = MathHelper.wrapAngleTo180_float(wantYaw - me.rotationYaw);
		float dPitch = wantPitch - me.rotationPitch;

		float stepYaw = clamp(dYaw * SMOOTHING, MAX_STEP);
		float stepPitch = clamp(dPitch * SMOOTHING, MAX_STEP);

		// setAngles(yaw, pitch) soma yaw*0.15 e subtrai pitch*0.15 (ja ajusta os angulos anteriores)
		me.setAngles(stepYaw / 0.15F, -stepPitch / 0.15F);
	}

	private static float clamp(float v, float max) {
		return v < -max ? -max : (v > max ? max : v);
	}

	private static EntityLivingBase findTarget(Minecraft mc) {
		EntityPlayer me = mc.thePlayer;
		List<Entity> list = mc.theWorld.loadedEntityList;
		EntityLivingBase best = null;
		float bestAngle = FOV;
		double rangeSq = RANGE * RANGE;
		for (int i = 0, l = list.size(); i < l; ++i) {
			Entity e = list.get(i);
			if (e == me || !(e instanceof EntityLivingBase) || e instanceof EntityArmorStand) {
				continue;
			}
			EntityLivingBase t = (EntityLivingBase) e;
			if (t.isDead || t.getHealth() <= 0.0F) {
				continue;
			}
			boolean isPlayer = t instanceof EntityPlayer;
			if (isPlayer ? !TARGET_PLAYERS : !(TARGET_MOBS && t instanceof EntityLiving)) {
				continue;
			}
			if (isPlayer && ((EntityPlayer) t).isSpectator()) {
				continue;
			}
			if (me.getDistanceSqToEntity(t) > rangeSq) {
				continue;
			}
			if (NEED_LINE_OF_SIGHT && !me.canEntityBeSeen(t)) {
				continue;
			}
			double dx = t.posX - me.posX;
			double dz = t.posZ - me.posZ;
			double dy = (t.posY + t.height * 0.8D) - (me.posY + me.getEyeHeight());
			float yaw = (float) (Math.atan2(dz, dx) * 180.0D / Math.PI) - 90.0F;
			float pitch = (float) (-(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * 180.0D / Math.PI));
			float ay = MathHelper.wrapAngleTo180_float(yaw - me.rotationYaw);
			float ap = pitch - me.rotationPitch;
			float angle = (float) Math.sqrt(ay * ay + ap * ap);
			if (angle <= bestAngle) {
				bestAngle = angle;
				best = t;
			}
		}
		return best;
	}
}
