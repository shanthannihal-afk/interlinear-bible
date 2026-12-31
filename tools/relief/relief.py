"""The heights of the Bible lands for the maps: relief.py TILES OUT

TILES holds five files of GMTED2010 (USGS, public domain): a_*.tif, 30 arc-seconds, and b_30N030E.tif, 15 arc-seconds;
and world.nc, every tenth point of ETOPO1 (NOAA, free to use and pass on; Amante and Eakins 2009, doi:10.7289/V5C8276M), from
https://coastwatch.pfeg.noaa.gov/erddap/griddap/etopo180.nc?altitude[(-90):10:(90)][(-180):10:(180)]
and N31E035.hgt.gz, the SRTM heights of NASA and the USGS (public domain) at one arc-second, from the terrain tiles on AWS.
Writes OUT/heights.bin, four grids that follow the map's own coordinates (x: longitude in degrees, y: Mercator,
growing southwards): the Bible lands from Rome to Persia, the Holy Land in finer steps, the whole world roughly, and Jerusalem with its valleys very finely. Little-endian:
  'HGT1', number of grids, then for each: float32 west, float32 top (map y), float32 cells per map unit, int32 columns, int32 rows,
  float32 metres in one step, then the heights as differences from what the neighbours foretell, in zigzag, two planes of bytes: low, high.
Needs numpy (Blender's Python has it)."""
import sys, struct, os, gzip
import numpy as np

DEG = np.pi / 180
map_y = lambda lat: -np.degrees(np.log(np.tan(np.pi / 4 + np.radians(lat) / 2)))
lat_of = lambda y: np.degrees(2 * np.arctan(np.exp(-np.radians(y))) - np.pi / 2)


def tiff(path):
    """An uncompressed 16-bit TIFF, as GMTED2010 comes."""
    b = open(path, 'rb').read(); e = '<' if b[:2] == b'II' else '>'
    at, = struct.unpack(e + 'I', b[4:8]); n, = struct.unpack(e + 'H', b[at:at + 2]); tag = {}
    for i in range(n):
        t, kind, count, v = struct.unpack(e + 'HHII', b[at + 2 + 12 * i:at + 14 + 12 * i]); tag[t] = (kind, count, v if kind == 4 or count > 2 else struct.unpack(e + 'H', b[at + 10 + 12 * i:at + 12 + 12 * i])[0])
    w, h = tag[256][2], tag[257][2]; assert tag.get(259, (0, 0, 1))[2] == 1, 'compressed'
    kind, count, v = tag[273]; first = struct.unpack(e + 'I', b[v:v + 4])[0] if count > 1 else v
    return np.frombuffer(b, e + 'i2', w * h, first).reshape(h, w).astype(np.float32)


class Heights:
    """Heights by longitude and latitude, from the finest tile that has them."""
    def __init__(self, folder):
        A = {(lon, lat): tiff(f'{folder}/a_{lat}N{lon:03d}E.tif') for lon in (0, 30) for lat in (10, 30)}
        self.a = np.vstack([np.hstack([A[0, 30], A[30, 30]]), np.hstack([A[0, 10], A[30, 10]])]); self.a_at = (0, 50, 120)
        b = tiff(f'{folder}/b_30N030E.tif'); self.b = b[-240 * 6:, 240 * 3:240 * 8]; self.b_at = (33, 36, 240)
        for g in (self.a, self.b): g[g < -500] = 0

    def _in(self, g, at, lon, lat):
        c = (lon - at[0]) * at[2] - .5; r = (at[1] - lat) * at[2] - .5
        c = np.clip(c, 0, g.shape[1] - 1.001); r = np.clip(r, 0, g.shape[0] - 1.001); i, j = c.astype(int), r.astype(int); u, v = c - i, r - j
        return (g[j, i] * (1 - u) + g[j, i + 1] * u) * (1 - v) + (g[j + 1, i] * (1 - u) + g[j + 1, i + 1] * u) * v

    def at(self, lon, lat):
        fine = (lon > 33.01) & (lon < 37.99) & (lat > 30.01) & (lat < 35.99)
        return np.where(fine, self._in(self.b, self.b_at, lon, lat), self._in(self.a, self.a_at, lon, lat))

    def grid(self, west, east, south, north, per):
        """Averages over the cells of a grid in map coordinates, [per] cells to the unit."""
        top = map_y(north); cols = round((east - west) * per); rows = round((map_y(south) - top) * per); k = max(1, round(150 / per)) if per < 150 else 2; total = 0
        for a in range(k):
            for b in range(k):
                x = west + (np.arange(cols) + (a + .5) / k) / per; y = top + (np.arange(rows) + (b + .5) / k) / per; total = total + self.at(*np.meshgrid(x, lat_of(y)))
        return west, top, per, total / (k * k)


def world(path, per):
    """The whole world but for its poles, [per] cells to the unit; the sea is level."""
    b = open(path, 'rb').read(); g = np.maximum(np.frombuffer(b[len(b) - 2 * 1081 * 2161:], '>i2').reshape(1081, 2161).astype(np.float32), 0)
    cols = round(360 * per); top = float(map_y(84.)); rows = round((map_y(-85.) - top) * per); total = 0
    for a in range(3):
        for c in range(3):
            i = np.clip((np.arange(cols) + (a + .5) / 3) / per * 6, 0, 2159.99); j = np.clip((lat_of(top + (np.arange(rows) + (c + .5) / 3) / per) + 90) * 6, 0, 1079.99)
            i0, j0 = i.astype(int), j.astype(int); u, v = (i - i0)[None, :], (j - j0)[:, None]
            total = total + (g[np.ix_(j0, i0)] * (1 - u) + g[np.ix_(j0, i0 + 1)] * u) * (1 - v) + (g[np.ix_(j0 + 1, i0)] * (1 - u) + g[np.ix_(j0 + 1, i0 + 1)] * u) * v
    return -180, top, per, total / 9


def city(path, west, east, south, north, per):
    """Jerusalem and the hills around it, from one-second heights."""
    g = np.frombuffer(gzip.open(path).read(), '>i2').reshape(3601, 3601).astype(np.float32); assert g.min() > -500, 'holes'
    top = float(map_y(north)); cols = round((east - west) * per); rows = round((float(map_y(south)) - top) * per); total = 0
    for a in range(2):
        for b in range(2):
            c = (west + (np.arange(cols) + (a + .5) / 2) / per - 35) * 3600; r = (32 - lat_of(top + (np.arange(rows) + (b + .5) / 2) / per)) * 3600
            i, j = c.astype(int), r.astype(int); u, v = (c - i)[None, :], (r - j)[:, None]
            total = total + (g[np.ix_(j, i)] * (1 - u) + g[np.ix_(j, i + 1)] * u) * (1 - v) + (g[np.ix_(j + 1, i)] * (1 - u) + g[np.ix_(j + 1, i + 1)] * u) * v
    return west, top, per, total / 4


def pack(west, top, per, h, step):
    q = np.round(h / step).astype(np.int32); p = np.pad(q, ((1, 0), (1, 0))); a, b, c = p[1:, :-1], p[:-1, 1:], p[:-1, :-1]
    guess = np.where(c >= np.maximum(a, b), np.minimum(a, b), np.where(c <= np.minimum(a, b), np.maximum(a, b), a + b - c))  # as LOCO-I does
    d = q - guess; z = np.where(d >= 0, 2 * d, -2 * d - 1).astype(np.uint16)
    return struct.pack('<fffiif', west, top, per, h.shape[1], h.shape[0], step) + (z & 255).astype(np.uint8).tobytes() + (z >> 8).astype(np.uint8).tobytes()


if __name__ == '__main__':
    H = Heights(sys.argv[1]); out = sys.argv[2]; os.makedirs(out, exist_ok=True)
    if len(sys.argv) > 3:  # sizes to choose from
        for name, box, pers, steps in (('all', (9, 56, 21, 44), (12, 15, 20), (15, 25)), ('holy', (33.9, 36.9, 29.4, 34.1), (60, 90, 120), (8, 12))):
            for per in pers:
                g = H.grid(*box, per)
                for s in steps: open(f'{out}/try-{name}-{per}-{s}.bin', 'wb').write(pack(*g, s)); print(name, per, s, g[3].shape, g[3].min(), g[3].max())
    else:
        G = [pack(*H.grid(9, 56, 21, 44, 15), 20), pack(*H.grid(33.9, 36.9, 29.4, 34.1, 80), 10), pack(*world(sys.argv[1] + '/world.nc', 2), 100),
             pack(*city(sys.argv[1] + '/N31E035.hgt.gz', 35.12, 35.34, 31.67, 31.88, 2000), 2)]
        open(out + '/heights.bin', 'wb').write(b'HGT1' + struct.pack('<i', len(G)) + b''.join(G))
    for n, lon, lat, real in (('Jerusalem', 35.23, 31.78, 760), ('Jericho', 35.46, 31.86, -250), ('Dead Sea', 35.48, 31.5, -430), ('Hermon', 35.857, 33.416, 2814), ('Sinai', 33.975, 28.539, 2285), ('Ararat', 44.298, 39.702, 5137), ('Galilee', 35.59, 32.82, -212)):
        print(n, round(float(H.at(np.array([lon]), np.array([lat]))[0])), 'should be about', real)
