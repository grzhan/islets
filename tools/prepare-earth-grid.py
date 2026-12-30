"""Quantize SRTM15+ for the two tabletop globes (optional source preparation).

    python tools/prepare-earth-grid.py earth_relief_15m_p.grd

Input is the GMT pixel-registered SRTM15+ v2.7 Earth relief grid.
https://oceania.generic-mapping-tools.org/server/earth/earth_relief/earth_relief_15m_p.grd
Requires numpy and h5py. The resulting vertex heights are checked in.
"""
import hashlib
from pathlib import Path
import sys

import h5py
import numpy as np

SOURCE_HASH = "f5bbbc7880762aee8a8c7a2991fe27c8cb143e8faa14cbf14f1ae970356a510b"


def prepare(path):
    actual = hashlib.sha256(path.read_bytes()).hexdigest()
    if actual != SOURCE_HASH:
        raise ValueError(f"Expected the original v2.7 grid. Received {actual}")
    with h5py.File(path, "r") as grid:
        assert grid["z"].shape == (720, 1440)
        assert grid["lat"][0] == -89.875 and grid["lon"][0] == -179.875
        field = grid["z"]
        assert "_FillValue" not in field.attrs or not np.any(field[:] == field.attrs["_FillValue"])
        # The input runs south to north and measures the centres of cells.
        meters = np.flipud(field[:].astype(np.float64)) * field.attrs["scale_factor"].item()

    # Mean of the four pixels around each half-degree vertex. Longitude
    # wraps through the date line. The poles each share one value.
    avg = np.pad(meters, ((1, 1), (0, 0)), mode="edge")
    avg = (avg[0::2] + avg[1::2]) / 2
    avg = (avg[:, ::2] + np.roll(avg[:, 1::2], 1, axis=1)) / 2
    for row in (0, -1):
        avg[row] = avg[row].mean()
    heights = np.where(avg > 0, 1 + np.rint(avg / 25), 0)
    assert heights.shape == (361, 720)
    assert heights.max() < 256
    assert heights[118:128, 525:550].max() > 202  # High Asia
    assert heights[180, 70] == 0                  # Central Pacific
    target = Path(__file__).parent / "planet-maps" / "height.bin"
    target.write_bytes(heights.astype("uint8").tobytes())
    print(target, heights.shape, (heights.max() - 1) * 25, "m")


if __name__ == "__main__":
    prepare(Path(sys.argv[1]))
