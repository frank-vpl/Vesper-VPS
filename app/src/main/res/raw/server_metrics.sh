# Fixed, read-only probe. No host fields, paths or user input are interpolated.
LC_ALL=C
export LC_ALL
exec 2>/dev/null

sample() {
    awk -v k="$1" '$1=="cpu" {print k "=" $2,$3,$4,$5,$6,$7,$8,$9; exit}' /proc/stat
    awk -v k="$1" 'NR==1 {print k "_time=" $1}' /proc/uptime
    awk -v k="$1" 'NR>2 && $1!="lo:" && NF>=17 {rx+=$2; tx+=$10; n++}
        END {if(n) printf "%s_rx=%.0f\n%s_tx=%.0f\n", k,rx,k,tx}' /proc/net/dev
}
sample first
# Read distribution labels as data. Never execute the contents of os-release.
for file in /etc/os-release /usr/lib/os-release; do
    if [ -r "$file" ]; then
        awk -F= '/^(PRETTY_NAME|ID|NAME|VERSION_ID)=/ {
            key=$1; sub(/^[^=]*=/,""); gsub(/^"|"$/,""); print key "=" $0
        }' "$file"
        break
    fi
done
printf 'os=%s\n' "$(uname -s)"
printf 'kernel=%s\n' "$(uname -r)"
printf 'arch=%s\n' "$(uname -m)"
printf 'online=%s\n' "$(getconf _NPROCESSORS_ONLN)"
awk -F: '
    function field(k,v) {
        gsub(/^[ \t]+|[ \t]+$/,"",v)
        if (!seen[k]++ && length(v)) print k "=" substr(v,1,160)
    }
    /^processor[ \t]*:/ {threads++}
    /^model name[ \t]*:/ {field("model",$2)}
    /^(Hardware|Processor|cpu model)[ \t]*:/ {field("hardware",$2)}
    /^vendor_id[ \t]*:/ {field("vendor",$2)}
    /^cpu MHz[ \t]*:/ {field("mhz",$2)}
    /^cache size[ \t]*:/ {field("cache",$2)}
    /^physical id[ \t]*:/ {socket=$2}
    /^core id[ \t]*:/ {if (!core[socket,$2]++) cores++}
    END {if (threads) print "threads=" threads; if (cores) print "cores=" cores}
' /proc/cpuinfo
awk '/^(MemTotal|MemAvailable|MemFree|Buffers|Cached|SwapTotal|SwapFree):/ {
    sub(/:$/,"",$1); print $1 "=" $2
}' /proc/meminfo
df -Pk / | awk 'NR==2 && NF>=6 {
    print "diskTotal=" $(NF-4); print "diskUsed=" $(NF-3); print "diskAvailable=" $(NF-2)
}'
awk 'NR==1 {print "load=" $1,$2,$3; print "tasks=" $4}' /proc/loadavg
sleep 1
sample last
printf 'vesper_end=1\n'
