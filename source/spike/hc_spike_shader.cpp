// a spike, not shipped: does half-life 2's own engine (hl2.exe, whose materialsystem the 2015 singleplayer sdk
// matches) take a mod's shader dll's LightmappedGeneric over its stock one, as deathmatch's 2025 engine does?
// digging through half-life's walls draws them with such a copy (game_shader_generic_halfcraft.dll on hl2dm), so
// digging on hl2 hangs on it. this one draws nothing of its own: it says it was loaded and picked, and falls back to
// Wireframe, so the world's walls show as wireframe where it was picked.
//
// game_shader_dx9.dll in the mod's bin\ (HalfCraft's game-hl2\bin). it logs to the console (game-hl2\console.log
// with -condebug, which HalfCraft gives) and to halfcraft_spike.log in the engine's working folder (half-life 2's,
// when HalfCraft starts it). tools/build/spike_hl2_shader.py builds it.

#include <stdio.h>

namespace
{
	// before valve's headers: tier0's protected_things.h may stand in for fopen after them
	void append_to_log(const char* line)
	{
		FILE* file = fopen("halfcraft_spike.log", "a");
		if (file) {
			fputs(line, file);
			fclose(file);
		}
	}
}

#include "shaderlib/cshader.h"
#include "tier0/dbg.h"
#include "tier1/strtools.h"

// memdbgon must be the last include file in a .cpp file!!!
#include "tier0/memdbgon.h"

namespace
{
	int picked = 0;  // materials the engine gave this LightmappedGeneric

	void say(const char* line)
	{
		Msg("%s", line);
		append_to_log(line);
	}

	struct Loaded
	{
		Loaded()
		{
			say("[halfcraft] spike: game_shader_dx9.dll loaded\n");
		}
	} loaded;
}

BEGIN_SHADER(LightmappedGeneric, "HalfCraft spike: the stock name, falling back to Wireframe")

	BEGIN_SHADER_PARAMS
	END_SHADER_PARAMS

	SHADER_FALLBACK
	{
		++picked;
		if (picked <= 5 || picked % 100 == 0) {
			char line[160];
			V_snprintf(line, sizeof(line), "[halfcraft] spike: LightmappedGeneric from game_shader_dx9.dll picked (%d materials so far)\n", picked);
			say(line);
		}
		return "Wireframe";
	}

	SHADER_INIT
	{
	}

	SHADER_DRAW
	{
	}

END_SHADER
