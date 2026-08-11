#!/usr/bin/env python3
"""Generate a simple Java Edition pillager combat map."""

from __future__ import annotations

import gzip
import math
import shutil
import time
import zipfile
from copy import deepcopy
from collections import defaultdict
from io import BytesIO
from pathlib import Path

import anvil
from nbt import nbt


ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "build" / "generated-maps"
WORLD = OUT / "Pillager Occupied Superflat"
REGION = WORLD / "region"

SURFACE_Y = 12
BUILD_Y = SURFACE_Y + 1


def block(name: str, **props: str) -> anvil.Block:
	return anvil.Block.from_name(name, properties=props or None)


AIR = block("minecraft:air")
BEDROCK = block("minecraft:bedrock")
STONE = block("minecraft:stone")
DIRT = block("minecraft:dirt")
GRASS = block("minecraft:grass_block")
COBBLE = block("minecraft:cobblestone")
MOSSY = block("minecraft:mossy_cobblestone")
OAK = block("minecraft:oak_planks")
DARK_OAK = block("minecraft:dark_oak_planks")
SPRUCE = block("minecraft:spruce_planks")
LOG = block("minecraft:dark_oak_log", axis="y")
HAY = block("minecraft:hay_block", axis="y")
GLASS = block("minecraft:glass")
TORCH = block("minecraft:torch")
LANTERN = block("minecraft:lantern", hanging="false")
CHEST_N = block("minecraft:chest", facing="north", type="single", waterlogged="false")
SPAWNER = block("minecraft:spawner")
LADDER_S = block("minecraft:ladder", facing="south", waterlogged="false")
IRON_BARS = block("minecraft:iron_bars", east="true", north="true", south="true", west="true", waterlogged="false")
FENCE = block("minecraft:oak_fence", east="false", north="false", south="false", west="false", waterlogged="false")
WALL = block("minecraft:cobblestone_wall", east="none", north="none", south="none", west="none", up="true", waterlogged="false")
PATH = block("minecraft:dirt_path")
RED_BANNER = block("minecraft:red_banner", rotation="8")
WHITE_BANNER = block("minecraft:white_banner", rotation="8")
TARGET = block("minecraft:target")
SCAFFOLD = block("minecraft:scaffolding", bottom="true", distance="0", waterlogged="false")


class MapWriter:
	def __init__(self) -> None:
		self.regions: dict[tuple[int, int], anvil.EmptyRegion] = {}
		self.entities: dict[tuple[int, int], list[nbt.TAG_Compound]] = defaultdict(list)
		self.block_entities: dict[tuple[int, int], list[nbt.TAG_Compound]] = defaultdict(list)

	def region(self, x: int, z: int) -> anvil.EmptyRegion:
		key = (x // 512, z // 512)
		if key not in self.regions:
			self.regions[key] = anvil.EmptyRegion(*key)
		return self.regions[key]

	def set(self, x: int, y: int, z: int, b: anvil.Block) -> None:
		self.region(x, z).set_block(b, x, y, z)

	def fill(self, x1: int, y1: int, z1: int, x2: int, y2: int, z2: int, b: anvil.Block) -> None:
		for y in range(min(y1, y2), max(y1, y2) + 1):
			for z in range(min(z1, z2), max(z1, z2) + 1):
				for x in range(min(x1, x2), max(x1, x2) + 1):
					self.set(x, y, z, b)

	def hollow_box(self, x1: int, y1: int, z1: int, x2: int, y2: int, z2: int, wall: anvil.Block, floor: anvil.Block | None = None) -> None:
		self.fill(x1, y1, z1, x2, y2, z2, AIR)
		self.fill(x1, y1, z1, x2, y1, z2, floor or wall)
		self.fill(x1, y2, z1, x2, y2, z2, wall)
		self.fill(x1, y1, z1, x2, y2, z1, wall)
		self.fill(x1, y1, z2, x2, y2, z2, wall)
		self.fill(x1, y1, z1, x1, y2, z2, wall)
		self.fill(x2, y1, z1, x2, y2, z2, wall)

	def add_entity(self, chunk_x: int, chunk_z: int, tag: nbt.TAG_Compound) -> None:
		self.entities[(chunk_x, chunk_z)].append(tag)

	def add_block_entity(self, x: int, y: int, z: int, tag: nbt.TAG_Compound) -> None:
		self.block_entities[(x // 16, z // 16)].append(tag)

	def chest(self, x: int, y: int, z: int, items: list[tuple[int, str, int]]) -> None:
		self.set(x, y, z, CHEST_N)
		tag = compound(
			id=string("minecraft:chest"),
			x=int_tag(x),
			y=int_tag(y),
			z=int_tag(z),
			Items=list_tag(nbt.TAG_Compound, [item(slot, item_id, count) for slot, item_id, count in items]),
		)
		self.add_block_entity(x, y, z, tag)

	def spawner(self, x: int, y: int, z: int, mob_id: str, count: int = 2, nearby: int = 8, player_range: int = 24) -> None:
		self.set(x, y, z, SPAWNER)
		tag = compound(
			id=string("minecraft:mob_spawner"),
			x=int_tag(x),
			y=int_tag(y),
			z=int_tag(z),
			Delay=short(80),
			MinSpawnDelay=short(160),
			MaxSpawnDelay=short(420),
			SpawnCount=short(count),
			MaxNearbyEntities=short(nearby),
			RequiredPlayerRange=short(player_range),
			SpawnRange=short(6),
			SpawnData=compound(id=string(mob_id)),
		)
		self.add_block_entity(x, y, z, tag)

	def save(self) -> None:
		REGION.mkdir(parents=True, exist_ok=True)
		for (rx, rz), region in self.regions.items():
			save_region_with_extras(region, self.entities, self.block_entities, REGION / f"r.{rx}.{rz}.mca")


def int_tag(value: int) -> nbt.TAG_Int:
	return nbt.TAG_Int(value=value)


def short(value: int) -> nbt.TAG_Short:
	return nbt.TAG_Short(value=value)


def byte(value: int) -> nbt.TAG_Byte:
	return nbt.TAG_Byte(value=value)


def long(value: int) -> nbt.TAG_Long:
	return nbt.TAG_Long(value=value)


def string(value: str) -> nbt.TAG_String:
	return nbt.TAG_String(value=value)


def double(value: float) -> nbt.TAG_Double:
	return nbt.TAG_Double(value=value)


def float_tag(value: float) -> nbt.TAG_Float:
	return nbt.TAG_Float(value=value)


def compound(**tags: nbt.TAG) -> nbt.TAG_Compound:
	root = nbt.TAG_Compound()
	for name, tag in tags.items():
		tag.name = name
		root.tags.append(tag)
	return root


def list_tag(tag_type: type[nbt.TAG], tags: list[nbt.TAG] | None = None, name: str = "") -> nbt.TAG_List:
	root = nbt.TAG_List(name=name, type=tag_type)
	for tag in tags or []:
		root.tags.append(tag)
	return root


def pos_list(x: float, y: float, z: float) -> nbt.TAG_List:
	return list_tag(nbt.TAG_Double, [double(x), double(y), double(z)], "Pos")


def rot_list(yaw: float = 0.0, pitch: float = 0.0) -> nbt.TAG_List:
	return list_tag(nbt.TAG_Float, [float_tag(yaw), float_tag(pitch)], "Rotation")


def item(slot: int, item_id: str, count: int) -> nbt.TAG_Compound:
	return compound(Slot=byte(slot), id=string(item_id), Count=byte(count))


def mob(mob_id: str, x: float, y: float, z: float, yaw: float = 0.0, captain: bool = False) -> nbt.TAG_Compound:
	tag = compound(
		id=string(mob_id),
		Pos=pos_list(x, y, z),
		Rotation=rot_list(yaw, 0.0),
		Motion=list_tag(nbt.TAG_Double, [double(0), double(0), double(0)], "Motion"),
		FallDistance=float_tag(0),
		Health=float_tag(24 if "pillager" in mob_id else 20),
		PersistenceRequired=byte(1),
	)
	if captain:
		c = byte(1)
		c.name = "PatrolLeader"
		tag.tags.append(c)
	return tag


def save_region_with_extras(region: anvil.EmptyRegion, entities, block_entities, path: Path) -> None:
	chunks_data = []
	for chunk in region.chunks:
		if chunk is None:
			chunks_data.append(None)
			continue
		nbt_data = chunk.save()
		level = nbt_data["Level"]
		cx = level["xPos"].value
		cz = level["zPos"].value
		if (cx, cz) in entities:
			level["Entities"].tags.extend(entities[(cx, cz)])
		if (cx, cz) in block_entities:
			level["TileEntities"].tags.extend(block_entities[(cx, cz)])
		chunk_data = BytesIO()
		nbt_data.write_file(buffer=chunk_data)
		chunks_data.append(__import__("zlib").compress(chunk_data.getvalue()))

	chunks_bytes = bytes()
	offsets = []
	for chunk in chunks_data:
		if chunk is None:
			offsets.append(None)
			continue
		payload = len(chunk + b"\x02").to_bytes(4, "big") + b"\x02" + chunk
		sector_offset = len(chunks_bytes) // 4096
		sector_count = math.ceil(len(payload) / 4096)
		offsets.append((sector_offset, sector_count))
		payload += bytes((4096 - (len(payload) % 4096)) % 4096)
		chunks_bytes += payload

	locations_header = bytes()
	for offset in offsets:
		if offset is None:
			locations_header += bytes(4)
		else:
			locations_header += (offset[0] + 2).to_bytes(3, "big") + offset[1].to_bytes(1, "big")

	final = locations_header + bytes(4096) + chunks_bytes
	final += bytes((4096 - (len(final) % 4096)) % 4096)
	path.write_bytes(final)


def flat_base(w: MapWriter) -> None:
	for cx in range(0, 16):
		for cz in range(0, 16):
			for x in range(cx * 16, cx * 16 + 16):
				for z in range(cz * 16, cz * 16 + 16):
					w.set(x, 0, z, BEDROCK)
					w.fill(x, 1, z, x, 8, z, STONE)
					w.fill(x, 9, z, x, 11, z, DIRT)
					w.set(x, SURFACE_Y, z, GRASS)


def road(w: MapWriter, x1: int, z1: int, x2: int, z2: int, width: int = 3) -> None:
	if x1 == x2:
		w.fill(x1 - width, SURFACE_Y, z1, x1 + width, SURFACE_Y, z2, PATH)
	else:
		w.fill(x1, SURFACE_Y, z1 - width, x2, SURFACE_Y, z1 + width, PATH)


def house(w: MapWriter, x: int, z: int, name: str, ruined: bool = False) -> None:
	y = BUILD_Y
	w.fill(x, y, z, x + 8, y, z + 8, OAK)
	for yy in range(y + 1, y + 5):
		w.fill(x, yy, z, x + 8, yy, z, COBBLE)
		w.fill(x, yy, z + 8, x + 8, yy, z + 8, COBBLE)
		w.fill(x, yy, z, x, yy, z + 8, COBBLE)
		w.fill(x + 8, yy, z, x + 8, yy, z + 8, COBBLE)
		w.fill(x + 1, yy, z + 1, x + 7, yy, z + 7, AIR)
	w.fill(x - 1, y + 5, z - 1, x + 9, y + 5, z + 9, DARK_OAK)
	w.fill(x + 4, y + 1, z, x + 4, y + 2, z, AIR)
	w.set(x + 2, y + 2, z, GLASS)
	w.set(x + 6, y + 2, z + 8, GLASS)
	if ruined:
		w.fill(x + 6, y + 4, z + 6, x + 9, y + 5, z + 9, AIR)
		w.fill(x - 1, y + 1, z + 2, x - 1, y + 3, z + 4, AIR)
	w.chest(x + 6, y + 1, z + 6, [(0, "minecraft:bread", 6), (1, "minecraft:arrow", 16), (2, name, 1)])


def tower(w: MapWriter, cx: int, zc: int, label_item: str, captain: bool = False) -> None:
	y = BUILD_Y
	x1, x2, z1, z2 = cx - 7, cx + 7, zc - 7, zc + 7
	w.fill(x1, y, z1, x2, y, z2, DARK_OAK)
	for x, z in [(x1, z1), (x2, z1), (x1, z2), (x2, z2)]:
		w.fill(x, y + 1, z, x, y + 20, z, LOG)
	for level in [y + 6, y + 12, y + 18]:
		w.fill(x1, level, z1, x2, level, z2, DARK_OAK)
		w.fill(x1, level + 1, z1, x2, level + 2, z1, FENCE)
		w.fill(x1, level + 1, z2, x2, level + 2, z2, FENCE)
		w.fill(x1, level + 1, z1, x1, level + 2, z2, FENCE)
		w.fill(x2, level + 1, z1, x2, level + 2, z2, FENCE)
	w.fill(x1 - 1, y + 21, z1 - 1, x2 + 1, y + 21, z2 + 1, DARK_OAK)
	for yy in range(y + 1, y + 20):
		w.set(cx + 6, yy, zc, LADDER_S)
	w.chest(cx - 2, y + 19, zc - 2, [(0, "minecraft:crossbow", 1), (1, "minecraft:arrow", 32), (2, label_item, 1), (3, "minecraft:emerald", 4)])
	w.spawner(cx + 2, y + 19, zc + 2, "minecraft:pillager", count=2, nearby=10)
	for dx, dz in [(-4, -4), (4, -4), (-4, 4), (4, 4), (0, 0)]:
		w.add_entity(cx // 16, zc // 16, mob("minecraft:pillager", cx + dx + 0.5, y + 19, zc + dz + 0.5, captain=captain and dx == 0 and dz == 0))
	w.set(cx, y + 22, zc, RED_BANNER)


def bunker(w: MapWriter, x: int, z: int, mob_id: str, loot: str) -> None:
	w.hollow_box(x, 2, z, x + 18, 8, z + 14, MOSSY, STONE)
	w.fill(x + 1, 3, z + 1, x + 17, 7, z + 13, AIR)
	w.spawner(x + 9, 3, z + 7, mob_id, count=3, nearby=7, player_range=16)
	w.chest(x + 15, 3, z + 11, [(0, loot, 1), (1, "minecraft:iron_ingot", 5), (2, "minecraft:golden_apple", 1)])
	w.fill(x + 7, 8, z + 6, x + 11, SURFACE_Y, z + 8, AIR)
	w.fill(x + 7, SURFACE_Y, z + 6, x + 11, SURFACE_Y, z + 8, COBBLE)
	w.fill(x + 8, SURFACE_Y, z + 7, x + 10, SURFACE_Y, z + 7, AIR)
	for yy in range(3, SURFACE_Y + 1):
		w.set(x + 9, yy, z + 6, LADDER_S)


def village(w: MapWriter) -> None:
	road(w, 128, 222, 128, 68, 3)
	road(w, 82, 128, 174, 128, 3)
	w.fill(112, SURFACE_Y, 112, 144, SURFACE_Y, 144, PATH)
	w.set(128, BUILD_Y, 128, block("minecraft:bell", attachment="floor", facing="north", powered="false"))
	for hx, hz, ruined in [(98, 104, True), (112, 88, False), (145, 103, True), (90, 142, False), (143, 144, False), (120, 154, True), (156, 124, False), (104, 132, True)]:
		house(w, hx, hz, "minecraft:emerald", ruined)
	for x, z in [(118, 118), (137, 121), (122, 139), (143, 137)]:
		w.fill(x, BUILD_Y, z, x + 2, BUILD_Y + 1, z + 2, HAY)
	w.fill(160, BUILD_Y, 84, 182, BUILD_Y + 3, 106, FENCE)
	w.fill(164, BUILD_Y, 88, 178, BUILD_Y + 1, 102, AIR)
	w.add_entity(170 // 16, 95 // 16, mob("minecraft:ravager", 170.5, BUILD_Y, 95.5))
	for x, z in [(110, 118), (123, 115), (138, 114), (150, 127), (140, 150), (113, 146), (102, 130), (130, 133)]:
		w.add_entity(x // 16, z // 16, mob("minecraft:pillager", x + 0.5, BUILD_Y, z + 0.5))


def camps(w: MapWriter) -> None:
	w.fill(114, SURFACE_Y, 218, 142, SURFACE_Y, 244, PATH)
	w.chest(123, BUILD_Y, 232, [(0, "minecraft:stone_sword", 1), (1, "minecraft:shield", 1), (2, "minecraft:bow", 1), (3, "minecraft:arrow", 24), (4, "minecraft:bread", 12), (5, "minecraft:leather_chestplate", 1)])
	w.set(128, BUILD_Y, 224, block("minecraft:campfire", lit="true", signal_fire="false", waterlogged="false"))
	w.fill(118, BUILD_Y, 224, 120, BUILD_Y + 2, 230, WHITE_BANNER)
	w.fill(136, BUILD_Y, 224, 138, BUILD_Y + 2, 230, WHITE_BANNER)

	for x, z in [(70, 76), (190, 76), (70, 176), (190, 176)]:
		tower(w, x, z, "minecraft:ominous_banner", captain=(x, z) == (190, 76))

	w.fill(154, BUILD_Y, 56, 184, BUILD_Y + 4, 72, COBBLE)
	w.fill(156, BUILD_Y + 1, 58, 182, BUILD_Y + 3, 70, AIR)
	w.spawner(169, BUILD_Y + 1, 64, "minecraft:pillager", count=3, nearby=12)
	w.chest(180, BUILD_Y + 1, 68, [(0, "minecraft:crossbow", 1), (1, "minecraft:arrow", 48), (2, "minecraft:iron_axe", 1)])

	w.fill(76, BUILD_Y, 186, 108, BUILD_Y, 216, PATH)
	for x in range(80, 105, 6):
		w.set(x, BUILD_Y + 1, 200, TARGET)
	for x, z in [(83, 191), (91, 207), (103, 194)]:
		w.add_entity(x // 16, z // 16, mob("minecraft:pillager", x + 0.5, BUILD_Y, z + 0.5))


def final_bunker(w: MapWriter) -> None:
	w.hollow_box(108, 2, 104, 148, 9, 152, COBBLE, STONE)
	w.fill(110, 3, 106, 146, 8, 150, AIR)
	w.fill(126, 3, 106, 130, 8, 150, IRON_BARS)
	w.fill(127, 3, 106, 129, 8, 150, AIR)
	w.spawner(116, 3, 116, "minecraft:zombie", count=3, nearby=8, player_range=18)
	w.spawner(140, 3, 116, "minecraft:skeleton", count=2, nearby=8, player_range=18)
	w.spawner(128, 3, 142, "minecraft:pillager", count=2, nearby=10, player_range=24)
	w.chest(128, 3, 148, [(0, "minecraft:diamond", 2), (1, "minecraft:golden_apple", 2), (2, "minecraft:crossbow", 1), (3, "minecraft:emerald", 12)])
	for x, z, mob_id in [(118, 124, "minecraft:zombie"), (140, 124, "minecraft:skeleton"), (124, 140, "minecraft:pillager"), (134, 140, "minecraft:vindicator")]:
		w.add_entity(x // 16, z // 16, mob(mob_id, x + 0.5, 3, z + 0.5, captain=mob_id.endswith("pillager")))


def write_level_dat() -> None:
	template = find_level_template()
	if template:
		root = nbt.NBTFile(buffer=gzip.open(template, "rb"))
		data = root["Data"]
	else:
		root = nbt.NBTFile()
		data = compound()
		data.name = "Data"
		root.tags.append(data)

	remove_tags(data, "Player", "ServerBrands")
	set_tag(data, "DataVersion", int_tag(4554))
	set_tag(data, "Version", compound(Name=string("1.21.9"), Id=int_tag(4554), Snapshot=byte(0), Series=string("main")))
	set_tag(data, "LevelName", string("Pillager Occupied Superflat"))
	set_tag(data, "GameType", int_tag(0))
	set_tag(data, "allowCommands", byte(1))
	set_tag(data, "hardcore", byte(0))
	set_tag(data, "initialized", byte(1))
	set_tag(data, "Difficulty", byte(2))
	set_tag(data, "DifficultyLocked", byte(0))
	set_tag(data, "Time", long(1000))
	set_tag(data, "DayTime", long(1000))
	set_tag(data, "LastPlayed", long(int(time.time() * 1000)))
	set_tag(data, "RandomSeed", long(873645210))
	set_tag(data, "SpawnX", int_tag(128))
	set_tag(data, "SpawnY", int_tag(BUILD_Y + 1))
	set_tag(data, "SpawnZ", int_tag(232))
	set_tag(data, "SpawnAngle", float_tag(180.0))
	pos = nbt.TAG_Int_Array(name="pos")
	pos.value = [128, BUILD_Y + 1, 232]
	set_tag(data, "spawn", compound(pos=pos, pitch=float_tag(0), dimension=string("minecraft:overworld"), yaw=float_tag(180)))
	if "GameRules" not in data:
		set_tag(data, "GameRules", compound())
	gamerules = data["GameRules"]
	set_tag(gamerules, "doPatrolSpawning", string("false"))
	set_tag(gamerules, "doInsomnia", string("false"))
	set_tag(gamerules, "keepInventory", string("false"))
	set_tag(gamerules, "mobGriefing", string("true"))
	set_tag(data, "WorldGenSettings", worldgen_settings_from_template(data))
	with gzip.open(WORLD / "level.dat", "wb") as f:
		root.write_file(buffer=f)


def find_level_template() -> Path | None:
	candidates = [
		Path("/Users/daniel/Library/Application Support/ModrinthApp/profiles/Saddlemod (1)/saves/Thraxia/level.dat"),
		Path("/Users/daniel/Library/Application Support/ModrinthApp/profiles/Saddlemod/saves/San Francisco/level.dat"),
	]
	for path in candidates:
		if path.exists():
			return path
	return None


def remove_tags(compound_tag: nbt.TAG_Compound, *names: str) -> None:
	compound_tag.tags = [tag for tag in compound_tag.tags if tag.name not in names]


def set_tag(compound_tag: nbt.TAG_Compound, name: str, tag: nbt.TAG) -> None:
	tag.name = name
	for index, existing in enumerate(compound_tag.tags):
		if existing.name == name:
			compound_tag.tags[index] = tag
			return
	compound_tag.tags.append(tag)


def worldgen_settings_from_template(data: nbt.TAG_Compound) -> nbt.TAG_Compound:
	if "WorldGenSettings" in data:
		settings = deepcopy(data["WorldGenSettings"])
	else:
		settings = compound()
	set_tag(settings, "seed", long(873645210))
	set_tag(settings, "generate_features", byte(0))
	set_tag(settings, "bonus_chest", byte(0))
	dimensions = settings["dimensions"] if "dimensions" in settings else compound()
	set_tag(dimensions, "minecraft:overworld", compound(
		type=string("minecraft:overworld"),
		generator=compound(
			type=string("minecraft:flat"),
			settings=compound(
				biome=string("minecraft:plains"),
				features=byte(0),
				lakes=byte(0),
				layers=list_tag(
					nbt.TAG_Compound,
					[
						compound(height=int_tag(1), block=string("minecraft:bedrock")),
						compound(height=int_tag(8), block=string("minecraft:stone")),
						compound(height=int_tag(3), block=string("minecraft:dirt")),
						compound(height=int_tag(1), block=string("minecraft:grass_block")),
					],
				),
				structure_overrides=list_tag(nbt.TAG_String, []),
			),
		),
	))
	set_tag(settings, "dimensions", dimensions)
	return settings


def write_metadata() -> None:
	(WORLD / "session.lock").write_bytes(int(time.time() * 1000).to_bytes(8, "big", signed=True))
	(WORLD / "README-map.txt").write_text(
		"Pillager Occupied Superflat\n"
		"Spawn: 128 14 232\n"
		"Village center: 128 13 128\n"
		"Goal: clear the village, outposts, and underground bunkers. Break spawners to secure each area.\n",
		encoding="utf-8",
	)


def zip_world() -> Path:
	zip_path = OUT / "Pillager Occupied Superflat.zip"
	if zip_path.exists():
		zip_path.unlink()
	with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_DEFLATED) as zf:
		for path in WORLD.rglob("*"):
			if path.is_file():
				zf.write(path, path.relative_to(WORLD.parent))
	return zip_path


def main() -> None:
	if WORLD.exists():
		shutil.rmtree(WORLD)
	REGION.mkdir(parents=True)
	w = MapWriter()
	flat_base(w)
	village(w)
	camps(w)
	bunker(w, 54, 124, "minecraft:zombie", "minecraft:iron_sword")
	bunker(w, 184, 126, "minecraft:skeleton", "minecraft:bow")
	final_bunker(w)
	w.save()
	write_level_dat()
	write_metadata()
	zip_path = zip_world()
	print(WORLD)
	print(zip_path)


if __name__ == "__main__":
	main()
