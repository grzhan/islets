"""Sample the NASA/USGS elevation grids used by the orrery.

    python tools/prepare-inner-planets.py FOLDER

Use the GMT pixel-registered grids from the two addresses below.
https://oceania.generic-mapping-tools.org/server/mars/mars_relief/mars_relief_15m_p.grd
https://oceania.generic-mapping-tools.org/server/mercury/mercury_relief/mercury_relief_15m_p.grd
This offline preparation requires h5py and numpy. The height grids are in git.
"""
from pathlib import Path
import sys
import hashlib
import numpy as np
import h5py

# Name, meridian shift in degrees, minimum altitude and quantization in m,
# SHA-256 of the 15 arc minute, pixel registered GMT data.
PLANETS = (
    ("mars", 90, -9000, 125,
     "49ee09380df04e16225125896a7c41c84b97ec3622a7c55451c996314b21786e"),
    ("mercury", -90, -6000, 45,
     "8f34b6bc03272e494db77394134c3714aef417cb762b4b120bb698f14279fc15"),
)


def pack(folder, name, shift, low, step, expected):
    source = folder / f"{name}_relief_15m_p.grd"
    if hashlib.sha256(source.read_bytes()).hexdigest() != expected:
        raise ValueError(f"Unexpected grid version for {name}")
    with h5py.File(source, "r") as file:
        assert file["lon"][0] == -179.875 and file["lat"][0] == -89.875
        data = file["z"]
        assert data.shape == (720, 1440)
        scale = data.attrs["scale_factor"].item()
        offset = data.attrs["add_offset"].item() if "add_offset" in data.attrs else 0.0
        z = data[:].astype(float) * scale + offset

    # Register with the prime meridian of each VTAD albedo projection.
    z = np.roll(np.flipud(z), -4 * shift, axis=1)
    z = np.pad(z, ((1, 1), (0, 0)), mode="edge")
    z = 0.5 * (z[1::2] + z[0::2])
    z = 0.5 * (z[:, 0::2] + np.roll(z[:, 1::2], 1, axis=1))
    for pole in (0, -1):
        z[pole] = z[pole].mean()
    assert z.shape == (361, 720)
    code = np.rint((z - low) / step)
    assert code.min() >= 0 and code.max() <= 255
    if name == "mars":
        y, x = np.unravel_index(np.argmax(z), z.shape)
        assert 142 <= y <= 148 and 629 <= x <= 639  # Olympus Mons
    path = Path(__file__).parent / "planet-maps" / (name + ".bin")
    path.write_bytes(code.astype("uint8").tobytes())
    print(path.name, round(z.min()), round(z.max()), "m")


if __name__ == "__main__":
    for params in PLANETS:
        pack(Path(sys.argv[1]), *params)
