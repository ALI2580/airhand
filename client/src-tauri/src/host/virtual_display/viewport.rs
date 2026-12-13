//! Only advertise bounded virtual modes, never arbitrary resolutions from the network.
//! Keep both orientations available so rotation does not restart the virtual driver.
pub(super) const MODES: [(u32, u32); 24] = [
    (1920, 1080),
    (2560, 1440),
    (3840, 2160),
    (1366, 768),
    (1280, 720),
    (1600, 900),
    (1920, 1200),
    (2560, 1600),
    (1280, 800),
    (3440, 1440),
    (1920, 1280),
    (2160, 1440),
    (2880, 1920),
    (2048, 1536),
    (1600, 1200),
    (1920, 1440),
    (3392, 2400),
    (2262, 1600),
    (2400, 1080),
    (2340, 1080),
    (2520, 1080),
    (1920, 960),
    (1440, 1440),
    (2208, 1840),
];

pub(super) fn closest([w, h]: [u16; 2]) -> Option<(u32, u32)> {
    let (w, h) = (u32::from(w), u32::from(h));
    if w.min(h) < 240 || w.max(h) > 16384 || w.max(h) > 3 * w.min(h) {
        return None;
    }
    let (long, short) = (w.max(h) as f64, w.min(h) as f64);
    let &(x, y) = MODES.iter().min_by_key(|&&(x, y)| {
        // Prefer the correct aspect, then the closest size within a similar aspect.
        let ratio = (x as f64 * short / (y as f64 * long)).ln().abs();
        let size = (x as f64 / long).ln().abs();
        ((ratio * 30.0 + size) * 100000.0) as u32
    })?;
    Some(if w < h { (y, x) } else { (x, y) })
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn picks_tablet_and_rotates_without_stretching() {
        assert_eq!(closest([3392, 2400]), Some((3392, 2400)));
        assert_eq!(closest([2400, 3392]), Some((2400, 3392)));
        assert_eq!(closest([2160, 1440]), Some((2160, 1440)));
        assert_eq!(closest([1080, 2400]), Some((1080, 2400)));
        for (w, h) in MODES {
            assert_eq!(closest([w as u16, h as u16]), Some((w, h)));
            assert_eq!(closest([h as u16, w as u16]), Some((h, w)));
        }
    }
    #[test]
    fn rejects_unusable_sizes() {
        for invalid in [[0, 0], [65535, 65535], [100, 200], [720, 4096]] {
            assert_eq!(closest(invalid), None);
        }
    }
}
