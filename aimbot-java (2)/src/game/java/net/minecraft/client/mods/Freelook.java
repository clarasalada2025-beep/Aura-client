package net.minecraft.client.mods;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.MathHelper;

/**
 * Freelook: olha ao redor sem mudar para onde o personagem anda/mira.
 * F6 liga, F12 desliga (o menu da pagina usa essas teclas). Ligado, a camera vai para a 3a pessoa
 * e o mouse gira so a camera; ao desligar, volta para a visao que voce tinha.
 */
public class Freelook {

	public static final int KEY_ON = 0x40;
	public static final int KEY_OFF = 0x58;

	public static boolean active = false;
	public static float yaw;
	public static float pitch;
	private static int savedView = 0;

	public static void onKeyEvent(int key, boolean pressed) {
		if (!pressed) {
			return;
		}
		if (key == KEY_ON && !active) {
			setActive(true);
		} else if (key == KEY_OFF && active) {
			setActive(false);
		}
	}

	public static void setActive(boolean on) {
		Minecraft mc = Minecraft.getMinecraft();
		if (on) {
			if (mc == null || mc.thePlayer == null) {
				return;
			}
			yaw = mc.thePlayer.rotationYaw;
			pitch = mc.thePlayer.rotationPitch;
			savedView = mc.gameSettings.thirdPersonView;
			mc.gameSettings.thirdPersonView = 1;
			active = true;
		} else {
			active = false;
			if (mc != null) {
				mc.gameSettings.thirdPersonView = savedView;
			}
		}
		if (mc != null && mc.thePlayer != null && mc.ingameGUI != null) {
			mc.ingameGUI.getChatGUI().printChatMessage(
					new ChatComponentText("§b[Freelook] §f" + (on ? "ON" : "OFF")));
		}
	}

	/** Chamado todo quadro: se saiu do mundo, desliga. */
	public static void tick(Minecraft mc) {
		if (active && (mc.thePlayer == null || mc.theWorld == null)) {
			active = false;
		}
	}

	/** Aplica o movimento do mouse (ja em graus*1/0.15, como Entity.setAngles) a camera. */
	public static void look(float dx, float dy) {
		yaw += dx * 0.15F;
		pitch = MathHelper.clamp_float(pitch - dy * 0.15F, -90.0F, 90.0F);
	}
}
