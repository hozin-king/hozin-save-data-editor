package com.hozinking.tahubulatsavetool

import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

/**
 * Gerbang fixture v1.24.0 — file ASLI user:
 * - kas-save.dat Happy Mall Story (964 byte, SHA-256 cocok):
 *  parse + rakit ulang tanpa edit WAJIB byte-identik
 *  (game menulis zlib level 1; header nol di luar field).
 * - state_k3.bin / state_k4.bin DML dari folder dml_local
 *  HP user: k4 rakit ulang byte-identik (zlib level 9);
 *  k3 isi JSON identik (header waktu unix boleh berubah).
 * Fixture tertanam sebagai base64 karena push connector
 * hanya menerima file teks.
 */
class HappyMallDmlSaveTest {

    private fun fixture(b64: String): ByteArray =
        Base64.getDecoder().decode(b64)

    private companion object {
        val KAS_SAVE_DAT_B64: String =
            "AwAAAMewulUssbpVx7C6VcewulXHsLpVWD5O34sCmLYTdfu1oekNKISIlaaLtWQNBpA+dz1B6uNfsLpVx7C6Vb+xulXHsLpVU7O6" +
            "VcewulUbs7pVx7C6Vae9ulXHsLpV5766VcewulWrvrpVx7C6VSO9ulXHsLpVx7C6VcewulXHsLpVx7C6VcewulXHsLpVx7C6Vcew" +
            "ulW/sVcA+tiuBNcuZ+6vogeRmxK80L+iN0KDCJJ8gyMHSlyYvkSWO45DoBP4QYazrI6fuKwUhqTXQcO7q+TW8mrW04bdch8Y8vdC" +
            "JR/QgizVirwLSZscyM0cplGeOhh8ITq5b1bLhPQNbk+2wiLbztInvi+WCgqsBSWxFsaMWwYMcnJpf4ML59/QVf5JHzeylR+jWYX4" +
            "ordqNoRYCcH2/+KuylCljVaTyD9CVKbUeATC9k9H3Tsxw6RrvAaXQ9xFsa6yyo83VFW63aZKsavpvOkcsLPVG9B2ZqIZ5RE2g//x" +
            "EeCmGlPGm5O0MzcYgeaX8ziFKCHt8r4L3tDAqO7ZOrx9ErC8xUoM9shXfQ1RexTgKnWmM8ayQMNL/XQqYCccbEoJWuvysljBMIng" +
            "xBJKqk1HElHBskeD8OQki6a0QxK0PhCI73cdDepefHe9lX5MPS0nwbxfo2dfmDCKhFlJ3cRrn5BF8zbh6yPNO91iMjQ4SPyMtE0j" +
            "v4cjZfybngjq5YV7UHJtiIJosbGvsPOxBUuGMK5FjQRDTOuPRGux0Xy7OcrFgQ7Lq0JZQqrcxlcPRU8xNNLkMQ3s6RYoe8Y5CGzp" +
            "IvSyzfYI6mhuz01T6cH+vNVhbeWpMxNiAAD5SuLRJDm44tGmB/WHsL5CkSoDPVwcHrJFVauao5EhSEa6vGXZaj5+VsxLzJEO1W+k" +
            "KNXcD2Bn1+L1up/NQb3JLetHd4EytfvQePe/w9RH+QIVPu4UqB5R/YZAHEC5HdFqWnQPqKdNSiF8y9njs8CXaekT6Y6+/CEuc/Ad" +
            "QMP5wyoyNblNKE0nGDCK9hxRqeUrJaY+eGiMZzjNaV7kSTFFeuL7PORIYkO9F6wrM+Zy4fCX+rxTjb8H+2QxfmHZnDDEy6TfvwZA" +
            "0ta+52XHuuKPaqz0x1yUZ19Sbzt0Q28VCS4y8t1daXcfLC8uCjT++3kCWy7v8xsuexSk+6BSqG8y4Bqu15M3w8xf1jAhFFE2Jy0C" +
            "K882whE/QSGb118uYGkfY6go0atz9kc7cf8XAh8I32Z01ARCbxMDDz0y9H7cT7fn/MnQJ6WULU72KURTmobTgA=="
        val DML_K3_B64: String =
            "AmsNvCEFAABAQnic7X1bk+I4tvV7/4oOnnvm45KZVdlvxijBncambZNZ2RMTDhe4Mn2KBA6YupyJ/u+fZHPHsGQsWRDndMx0dWHZ" +
            "0pb2XVtL/6n4g9m7Hwevld8r1v/TKr9V/Gj8LRzHk9nPyu//+Zv+fRSNv4YzfxjEAf2lEn6bmGHwuggrv48Xo9Fvmx9aSYv0x3nw" +
            "jTb4zy+//vprRXOIpVV+/f3X5K/sl5D1YAzZb5XKbzu/PoWzeTQZs0fV9ZNRMI/t6XQypg2c8MssnL950XuYvF/dfGAUBsNw9nkS" +
            "zPY/PUoG6ITB4C0c7n57Ogu/LQnafWceztlIyHiY1Vc8+RqO5wlVf69//B6N3XgWBl/1yWIc7/azfsa+Rj+6/CB7nH6gomvdnma0" +
            "rZ2pGgTv0yB6XXa1/JU9aJEHrW96ftZbyyZNv1o7/Jk9CQbxIhh1ote3+WAyS4i7qVerH387aDmYjP97Ec7WU1D7cH9XvavXPt5W" +
            "DhtPR8HPcLgmvnbYYh4Hs4SUxs6jv387GHk9e+T746lmDIN2EqdPtSfNMLWmSSq73W3+tt1zpUMc29D9rt0i582r8NH9sjfKRBT0" +
            "t3Aeu9Pg+3h7WW7ub27vq9viQJs64XQyXYyCmHJyazFL/mQvfKhXa0cbnvwqk5dospjrS8Y0WknTA3bcyFE0DLm4N9EcHKvB2q3m" +
            "ZVt8HvrOy47sDLcI3pbdN6qcvIn7NvlOfkyjtE2PUj9lDb8Eo3m4oXYxG7wF83C4/43FeBS9R3H6IHlneygdzdsZyeto8jkY6W9B" +
            "7CxG4Zx1ffjJdBmGRqtLNU/wGnaC8XCU3cwNw/GyVTK1//r3+vGMLuQs3v91/nMeh+/+e/qOP6eK1I/pMi/b7YzdsS3b3Rm+bpsm" +
            "0T3S8p2+Rdy9bz/YTps+colm7j/q2c/E8fsufewZXeJ6dBkzFJ+p7So9c0miNYmjL9Fgs4hZDNn9+RDNqFCMgqRNPFtslm8YRKOf" +
            "XSpvsygYtSbj5EvzQ+PCXm5HX9if0XumaaGNHui89ujCzbRBHH3L5CzWbL87J6QqYR4f++p+86x271kUbE3ze/j+mdrNt2hKVzaO" +
            "l0yzMxPTcDyMxq+M0D8m0WpQ7K8Hdji76bFmB+RORqPPweDr/hhXesObTNmXDxiUikT3pxW8h3SajWDKVmN+QMV8MfvSmyWOwnL2" +
            "t5XKfyWjncezaJCxOGvZod+gRiqDctZiHP5IWtDvhHHGF+brt7dE59c9TZSKi2FbWVJEf/Z7jt12iOvuU6C5nmP7rGGG2RksZjNK" +
            "uEu9tXCHhVdDWz04tEvR3Am/U7doS10dGqYo0UsHQrRpMJ1NXqnvta/MNw1afouQntvTdHKsDWs2pI7c8XEsG/3XYh63thtmtPs7" +
            "62U6irZmap9elA7BIs2+qSkdgmtYbToGx/BKmor933Z/OOZ0bXjed/vZrtVVsD6daLIv0DtN5LM96RqW4avlOk/rO/2S5kEMw2VE" +
            "GlfBcLpm6cRRutgmsZX2/2Q47ZJGIIbXGlfKa6bRdBRbM912eoZadvvLbhma7rta2/A8qu+vS8/dXCnvLWdd+7Nf4pSf5gBd6zkG" +
            "ZciM7FD5g+kZrl6W53EeJyY8eLWOXZOojWYeDIdrAJkEZvTP2uVRvF37Ue0EPBtWq4wJKMLc1+pEam1LcdSidww6BOI37d2kaekD" +
            "ISbpEsvTMnIvJY6iq7mPl6/Lr9WPpTFTS21iyCTag9IB9EzNUitoLiFc+lwti1+ru6y1tSe19rpLTFutZ2w7mtVWOwmeU5bbWITJ" +
            "b6+VyZ2u7ZSlRY6yuWpfwdH+stUmAJ+1kvovwuR3V8rk+kvTdtpqedywbJbRV6tKbcfSWoozzcSyu5fP6h+ulNWbpqY/plpdbTBK" +
            "PQe1Ot00PM8kfs8xLMW76E7fLSlOKMLxH6+U40m3RxzF3G4a7Y5nGZZiG8NyUGoj0i5x9L3qwdLH4PatB5PVy12+zN1fq8wRtbqd" +
            "WMRpq+WyNjHaiosGOrZF1E5Cz9Tcrtrt7P7TxYt5rXqlYt50DL2kHPrx1ABRbNsdzbCa9rPawI24ZdVAFuHzq92Y1izNUqvGdFNT" +
            "q8oJdd00U20isE1eXMU2tW2bdDEcxfJuOLala2VFjUfD1qZalvTK87CKaL1rrVj4Q3tWW7Bg9llWVK1/YagWMupdKB3Ak21c/h5y" +
            "7VrLJFp2WcnuI8trscyU29FaalOgdASOWt/C66iuMn02PL1z+aJ2teUapkHULrDWd2zFxf1Ns08eTK2rVtpbjqarPrT3BzFNxXlo" +
            "z3bUKn/3eXlMXOGO8ydDv3ydd63VO8m+k1oHuu+WtcDHmLxnPCpOg7v9bldx3sLtW02iXX5hRe1aa4iajm39pdas/tG32qbiUgZb" +
            "f1S8xfzcMTzSetYctdXfn5yyErZFpO1ay5g6JAu5Y9NC/t4qHUDTIUSxyPcMR/NUi3xfcQU4S1+UlZAvImzXWkHV0pzHruZ5il0Y" +
            "6kp2nIvIl3U1voOi8mSOaL1r2Pq41volrflygBm100R+ioTK3J99ojhj9eDYrtc0lFsY/dH1yjoAcTRbozmt0gp1j27G2C37onFY" +
            "Ermv/19B09XWeVxCjUXHVixnhuITAeqT010tgQtQOwblx1u7fU/1Ge7rKO2rX21pHyGe4pyZ7ry4qg+4JiEeKWv7+Zjet02iNrpT" +
            "nlaihqdJFB9F7XVsYhmf/tcEuJfs8JedzC5iAq61zlFrE8U2vqOx/cEO0dSWQJkvllqp72pWW21VSPfF6ziGYiPQ05qm2rJXz3Z6" +
            "pCwggCI651rrPh/sT/6DZig+Cdu1LbXZDsdu2ooNrPGX6srTv+xu0ygpBCkia1db+NltKnYlVecQdMriTVs1n3deejZxPcUomLZj" +
            "tLWuoXYMz2odDJeBnpQUZBbRONdadnkJSSVbf9S8svaKLjmr9GC7xv8lddx+j0WYzhX49NdaAap3jF5PMVQik7gnQzXSdIs8KRa5" +
            "luHqanVfz+y7nWtw66+1BPRBc1QX1Xe0Xk9tBN8x2h1Ts1qKJ6KneY7irdqe3fM15/Jx9OrXWgV6KduUSgdgac5zR1Ps2/eMT2UZ" +
            "lmPepOEorkz0DE9TDYzgeKSk/ZIi+uZaa3DZbTwPiqugbMWAR72O5mi22vjZ0VqG6gSmo7Wp5rXV6n6PIcleAVJv41qrbzXX1VzF" +
            "cDe6bT8qNq6603c11R59226aipfCsFpGm1i24psITePPvtHivRtOnudpWH8ovhhU6/YdraSdkyL671prUdsO0Tz6L8WudbuvOczk" +
            "Kx3EH4aldgCPrBbJUbyB0u13u4oRnI12+6WpXUCdiN4x9EfFosEyuopDAs8oC7ypiAq+1lrQZt9Rfk1DR/urq/iGzkdLOXCQ7aiF" +
            "DXIoHxPHfSwNXqGIuF1rGaTmdLWWYSqudnXKwkU6ZlU8onV7fcU21u131S7Ds21e/imHxrVWQRLz5ZOhervUZPfuECtDXZU4jK7R" +
            "Um/eui+upxgY78++1npW7ex4xuMVZBSutRBR13qeagBxGrcRtVBsRHO8DuX2R7UZPJZC7GjPijcxHKK5/Stwaa+1CrBtsv0yT/Gl" +
            "ROqPUredl15HcU2QSZ7oUnQUpzKT66t911Ktf/7sG/qja5hPV4Ac1rjWqkStq/2lnOvbhuIhuH3LVQ4f88wuG+2UVrpQhNuvtSZQ" +
            "e7J11ReG9zSrpXZjtGdYmqd4CKb2QhxbscQ5fYu4XmmjKCJx11oV17YZPIFaZrMdXe0AnI7qe8FcqnQu4Nakx75qnDjXsp9NYvdU" +
            "Hy72+k5pRy4L6J2ba61NaWnPir3aftegVk5xIarrEWI2+4oBYp41p0kU4+E+23brOm4su7nWYoQEfdlXf11XUpLmO8aDWtlLh1Gi" +
            "f3lME7HNI7+8nZMirH+thQHsoJfyklt2OafbUozH7Ngvig/dUWvTKqvu7jxeZxlWv3qtrhXj86amGnOOaAwyRK1zVWJu+mjistnV" +
            "nNIyl4XYnQ32erleObRqsius1pHQnlSf6KC+ZYnoAQLY/Vp9ed20+2ozJLrdUw6pbJV1TddRV6a0S6wE8Pq1Ou9N2zBV15WpvsGj" +
            "q1jaLVJWNa8ARr/emlrSK2+D+chKP2h9tZnZjuYoRkHyHKNZVpB8JrvbTwbxWU7mSlldZ8XbxGor9iB0Gpp1Fe9+2orvfHXIc2m7" +
            "bUW5/bpjVJ2GiLbiUqqO4Xq2Y+iKk4CWXdbhETEsd61xYsd2HMW1w92+q5zdemznS+vZdBwvPfeys3F7nHetUZtuEkfxiSRP+VER" +
            "alnN0tLgYvjtWoOnpt23vBe/Q/+t2KlsOX1DbbTuaOV51vxc98veoCvkiTi+/WylINf/Wm1eVX5LRMew6M//XjdmjPQtmodDfTIa" +
            "hYM4mozJOPg8Shlrm21ONKUcHIduGB+8MpmG4+32rEGlsvd4w/+/rOmo6Ha3p3lG0zANyn6UIndZLX9zX03lpNIilv9gO9T32t2B" +
            "rgwXs2DdW3XT3VvwLfQmTCbIj2mUtulNpovpwZJVpovZ4C2Yp7Ow/Y3FeBS9R/GW3G0NuuVobdtKpJ7oHh2wbzZ3Y4DKYBRE7+Gw" +
            "G43CeUyZIJG9f23WY6UTBpNZMid31c3wo9c3+lLyyAmDwVs6iK0W40kcfYkOv741RKLblr2LVlPR+p5N57upeT6xiNN+8Xt9VpPv" +
            "MgW2FvxNN4ftHfJgUE23Qj3ZnjDtSTNMrWkSv026rt/vtTSPJC1dT+v2TjZfBlEJslj1n5sB6H3HIZZuHACoVx5sO5nvRmNbGbfT" +
            "U1Y39Z0fl7CRH2u1m+3fXd1ZJgBqB6LV6lMNQJfVsx8p83X7pmf0TIOKm0aX+0lLljxrEnjeezJ67CgUMXcnO5nhDEqXM6/RiciI" +
            "tCtal61cQvWeVVmPr/bh/q56V6/d1CtHjNiyD/KUkaTc6uH2RA839ze3VGJBDz3byQQt3uqkjsi4RWS4RtswabRIFYvRzggXtzrb" +
            "t8SAogM+MTXqGPccWyeuS1q+a+uGZvZsY+/rlfV6r9m1crStaz94vkdFz3c7dlrmuauzPiXCVLu73Rb33aWrBHEcDL6Gs05E9cPs" +
            "557y+Uwfj0KdaZnnaKxPFuN4dwyfJ5N5HM6M8Teqow7fXyovezqluid9d0vbf5ksXt/ih+BrSMbh+8+Mz3+ZhSH5NulSazKLglGb" +
            "6rigOflhBnP6TWYq9uVqRJ+0wi/heBjOUodIZ/rVoyo2q+m6b4O+8IO1+Edtp4EbhuNmMglZnxiHP+LmZoqymsxDZunCYTOdqPnS" +
            "AjPbe/D/LSscR+FMfwvGe35g8vtcG7xF4beU+H9tuG6PeYOtVhnux8rwHH2cLt2xx2wg2yrx110RUzKW+gWNpXFBY7m5oLHcXtBY" +
            "7i5oLB8Orce2l/bgGMTadRy/zCKq5jTqRn+L4kTx/mdjbxLlljRoR1/i3mL2ulFgK/t4/3FXGbKWTjgIo287bVfmbacta9CczGaT" +
            "7+GwNQteJ+P5oXL8Tr82W0RxhmKfRmOqvdMR7nu8M6q/Z7NgtHFa9c0UV0802/KB95ut+toMZWty21qXbEcUldt/3v+zEaSkVAzr" +
            "iVievXvn5+6vOw712oSv27bIA2HVOu5phb0MFtbv7/tpy+fWsq48udaADrxevalkt3SNdMujorWog3mkkffSW30uDQp3W1F/IcMJ" +
            "XT50yB99Og3Uf28d42/mjXaPP05cMHdpFMcsBv5t+efGGK6aPtKIYn8K03/ou2QV0lZTuVn/s/W3E0J+7tzfiJr7JAy/2rlPR39y" +
            "7ldKbRPHfJv0nnr65J06mcE4TrWI0Zrv9XJTpxro7kP9fjuokPvjwVADOivu4suX6Eeq5Kofq3cfNppumA6duZCJflla3b3n+4Tt" +
            "5/4m0XjO1KobB+/TbUVdv6ntc0a0clf3gyCmm3X6pdT3zfxc9ba6/7kRtW+jLLYfB0s7cFzXjBfv9hftWxCNWOYn7XeeNbR59BqN" +
            "9nT98lH8cxpu6yAukT1vwhpnk34o6nwUJbJxShCiuf42m4wnc+07DUcOw7h0TSlbjWNjuBdCJbY4DN73M7aV7aj2X5TqX+tradx4" +
            "CdNR8DOctZdp1ErwZRB8rn28/UfwpTb4x01QvfvHx8bd8B/3H78Mq58/Dxsf7z5vul7ZX30yDPdGNY9ni0G8mIX7MnH3cRNexdRu" +
            "t2fREMgFDa9m0edFHGYnpens2d/Hh8nJTYPJjC7T2FqNkqodPxjFwayy0/Lv/bVdkbA/vKxBLt9h+lozvdMn/NacWD0Y6rJFrJ9+" +
            "7Kz9l71/QI6YzxKKnm8Wwg+C+duY/SB8yh8cQnxdczs+O4pxes9/PfO1/x0z/0qFS/yML10XTdda5DTI+TEjtWmRznetIWLCD76R" +
            "OfoUv5FyzNPJzell0PbngkYWrYga/sFilMZYFaK5L5VjAz5mZrZISkiufzxNckMgyU0qIi3DavvgNJhDkpb+2hV+yEqzHm3vrLA5" +
            "j5IeJDs+1FrP4oNYtP4Rz+nN6Tm9PT2ltRuBc8q8FL+jNQ3vNOJ34qMkY/9no/qhVr+7v/94X6017j5Aao+Ss/ZYjk70hKkJf9vr" +
            "ZNb/9OwBhqyL5Egakxj9LsM0PCmE66m4K6SvPwgcuUeNjO+ASoP1uI8u8lIJnB63SH7NO+PHuUE/TZhwhd002vzDvgeGRohl5xu3" +
            "22Ws0uy7J8+qbVwS4A2WaC/y8koNuFNo1oXaujzcUgN+CeDyW4HjzqdXTjhMXJZQJZ8DI35iTZKx3ytjluOTmg78uO5JJ13ZwIH1" +
            "PPFcuPnMrVqQBQVq8aNwRueXUWBC64Bf6uoYBlhRNOk1kYoxL8fUgR2tHzdW6bSLZPdc035iZMnIG8c1p/j4Jt/IgR1tAAdApE7v" +
            "2VYClk48B1zMshk+itWBH1Crq+R3YE/rZfoCf/Sttkn8B3ZbiOM/d4zTdzBtiAC2FXB+/e4SaABmFnKRSK15rHoua9zAxCKHTOi4" +
            "86kdZGHByJWKLbKxQGWK5PjUseEe+gltnmp74E/WFUYfjaI2VqSpOlfTNJC5BS6OUCLyMn4DGFvkKwjV9VbfcYlzcg8jfH3N3hs5" +
            "+eWt979NzFW+9hhpy6ZvQTx4y86ONz4cy44v343m2mgWBsOfHfaRU2eA9l5z2EveJHmNvZS5sbTzzoiTnPX+ORj6PPqftF1Tax7d" +
            "WFm1/RqNRsl8LtPa1d+S/x1Nbi/f29qNd7v2I6kcbZ150if95z9SnmU/Opqs3wgSSqSgfIRIQUq8bu7QuAHcPWS4RYZoZyth5O4B" +
            "v1t8ZoJfBQOPDxnwmsiEbd6xF/T5RCZV8voewOU7IRXipz1fvvkGuXzIbVI4dODxnQj+JTEM/9BR2QTS8CrHDtw85KKq0zA3wK4C" +
            "VhfJ6axwkKfI4ERdRfVD/WhdxVZtQu3utlG/v280and3t9WjJG425D8c5b2M2oMGqj1ABUB1kaH6g+acvGHvxGzW6w1cpXL38ai2" +
            "ZMWavVEwjsPhw2SSlnKyix09P7kh4fhSTc95ac7OYLPmaOcK2cyrKnir1sWXvOUNcm/AjIMYV6jizj12tF2IDKbI9E7vqXfsPHPW" +
            "0IFjW2L1h05Fk7qGhtkCgJqbwQPP9sTGuXCTmdyU0LH7pwF8NkNHZTeIZUTuXHnaE3H4yoBvgVsrZutEgl7MUnsN8WovuSbG7/RP" +
            "VzgWrZS9ReVDIBwVKbaGS+W2RQX3xc0EBMgafkEvXWhC033Wur1E12eC92UNH21+lqh2tkefgQOXNfpizrrQHFg6ehYhZWKJZY0e" +
            "5cHK3EjZmvsMZKqs0QNHAW3aih99koXk5Xu07VlmSiMdfrfvdhzbPhmcbMaP3AVkvMQLbsr6nMyDXAa0Wy5L7/BJ7h3wHKDHI3LT" +
            "/AzuuQM2F2WWRDps+TXPHTK5KLskfvZT3udTPXfA5CLFKXTr4AzeQRVHFz58ZHTR7od43k+Zh8/juUPhOeJ98XYrj8N2/NwTX8gl" +
            "snThDMVTdPdJls/DabVQ0VGZe5a5J/8DsLmo7EhWnHXLN3q0DwWGL8tk8XHOB2BxUTG7eL7PpfM/oCAXML74yc/FOsDgopIp8Ro/" +
            "j7fzAdhbNHqh1dVnaB1U54G8NVm8wzn76AANirMUh7kfkMVFWl889+Tx1o5vk3IeApKV4uEb/vGdTE7ZlRUn8jH/x4JRrixnk3Py" +
            "UZQLWEf83Ke+JufoC9b5iqzxy5/f+YhiXJQdlJWe4vMYPqIdf6Q1xQ8/l9b/iIJc4K9J0Pp54qyPwOgiqA21Qe5HlFlGNku8y5BL" +
            "8aDMMtKbsqJcvuHfFz2/Kl5082yr3BfczJVgtfJsS9wXQ4SQwPq5eAeFuSi1KUvxcPIOMrpllk3lVzz3KLEsxlne+UFeOcmNBKg+" +
            "2/F8p29Y+zdX7LQqXE9yj5yHEoE6zqgnuQfOQ5kR4+7hmBdimqfvAd8QgXyIMg9DL6loGm1+HCngRIBFEGkGdtfAIScvvNqCkyqG" +
            "LirhRL39zHcgvVYtBs9Zk3A8zPU0r89th2tVdEL3NAUifaDck48OboDZF+k9n61+asePMHBFYBIWII/2qVVR/I7UpwQR6Glm1+er" +
            "w65VUdK8zLzhuQoU2GHgS1+CCUBGGOE4SVuFkw7gFgEolEelJhfARgjXER6+kUBDl5i2lQPeEcX0KJ8lwSXNSwLavwaLIMEdyksB" +
            "sMsl7gGfb5YR+CMyaxLQV/KYNQgBWWbB9vb4m5zjB2YZyLEEIUhGz6tJi53ukuCY5vLpEB4kcokkSHAu3ge2uMzU4pmmGEFDotpD" +
            "CRyUrMDJu9u3hg/MMJBeWbqTd/TAAoPJl+AF5dGcCCKyzMz0GaoTgURCD05COi45vM45fGR3y9wOPt/7QQiRKKoXurV3xiqgE1Nl" +
            "FvIVWIViVxvIsMOr7CLfNlkNYUdCN1TCQuQxBQhAEh6ekuWIcrpCCETywvc2agg/Eh19lJFWyRkNIxRJeHpTnjuaRxdBDD90mIfP" +
            "Iuz8IG/L+FbaXWPuY980/bZ2Gpuv8M5xDQITlnhR2RlbxzUESghNtEgCWsQljufrmu71XZ+vcq6GsAkRASJNw3kEoIL1Eutedwng" +
            "9C4QTCEElBfpIO1SwLn7itAKYQ2aBClo2hbh3PWAiIVl2rbl8JMaOk4GgrCFKMwRmWdZjt+lqpRz9MCzKBOX4DzuL3hLogQCEu7h" +
            "K8CsIeg0tFMjMrbZHj7v7CMLDMYvQfXk4H0U4QPFKUFwk/pRXsWD9rvRlr0Ey5Vj8gveXSjDauXzHBCcGtL78nw3Tt2DkMgUeD4J" +
            "/3PqHoREhlxPoVnes5xnBEZW4oWMZ+j+gmBkEqefV4BRnh0l5iT4DjkcZwRIBvOi8mIvXv4vCErWkLAAuTQQsMAocpGwAOwEB+fg" +
            "kQFGm2QSXM887g/CJEMnx2TEjfnsL0IlK7Vg8Qz2h7hkQH9KMAD87I9QycCRBwljz6H6ESYZ8Nwk6J08MS+EJCsTTTA/4xREJGvI" +
            "C1z4TsvXECgZ1DvyUp68FADDW+I1ydv8z+n2IFwy4PbL8Hry+W0ImgxmnJUzEIIng6fmlQcvCKIM7morj34RShmE9JVgxnLYYART" +
            "BjcfFYfvCKgMWWHF2y4IqAwwjwQjnCd4QThlyARwjX7nB3l1EHfi6yCebFPXLNv3WInJqRktXgOBENcg/IvqIgiEuYYq1UWmoZ/6" +
            "bN0MPZUFzvoyhLoGFkBkELwev+tRQ8BNQLED3CIZaE1Az25xD78gvLiU8XtO33rkpqBYLC/Snz5PAgruYctiIM7TAhB+Tc34bZOb" +
            "gIIQKtIkmHf8KKAH45dkAvJIcNG9bPVGoJgZlqRE+XUQBGIrL6Vy3gJAKDZAgchwLKWAe+TIAJd5RcM5+gcBsQH1I5F3eAlAkOMl" +
            "bgSfp0ARGhvcy5aiQfORUOyCLXleBO/4iyGZqbcABW/kVK6F0Ia2kuFz808dQZghAyZFjeYiAFlgoIMkqSBuCagjHDMIXiMyI33e" +
            "EhS7a0toTvo8AoqFwlKEOI8VqyMsM+TLyYklDeoLcR83rCM8M7AIUsLJvCSgkFhIhj1XNMBnxuoQxgzJsBQOyuNO1yGQWekMxCu9" +
            "EL6sTOSLfHyDYMvKLCY7JwtXR6BlKIvL5//s/CBmUyya29/H4ZA9jGeL8GCYmbtmH8Tvmrkdo/fsEP3x1HwX3jGrF4RmU3aL/DnL" +
            "5H8eBYOv/nsw+xrG4lesaWr6o9/VnEfCh0pSR5Bylzr5WXM7mP2cx8HIj+ajYDwUP7t20/U03SS+7rzQ/zL9+o86Z41iHWHfwUvo" +
            "REZjmYTccRICfLkT6B6pRy3SnTggpPGjwU1IwU0OoeetChFS8I43kS5GITqAl3fiaLH4OsZMQviKceoIKK/MCycz6eCr6KojxDy4" +
            "ICJLujIJ4VS+CDwPnexrSBV1pnx5OQvdUIOiUKmslYeQohfEiYwuMgnhlZGitQrSWYuXELRbgjD/pdp1RghfGXAd4uwBGZG+ILxK" +
            "q9iZBKH12EUcRgi3h45Vi0yCFzGHEHevRATZQnQggBxk1qVLOt+hizoC4jsB5SIeiK+IiEA4PqCy5Ore2o8ar86CgHyo9laqC5+H" +
            "EHSYAUW5F0MIukoG3aUklZAc5hAh28ENGKlmhK0Ir/oFdh1E61LdE0YGr85COHfAGkp1T3LQgdDu0BXzcmPDHHyFcO+gNZQuIJyS" +
            "DgHwAGfJ9094WQuZdXSsVarHyFaE09FCmHgoyJWbmcuzIgWrGhsiMUoKrUjBG94bUl3fPFqrIGae/BXh1VrFwvWLcRgRjh5aj0uJ" +
            "chGaHko7yI+pOFOlCFUPhuvSV4SXkKIIA9I33DgzjAhmD2bhpa8IpzlEiHuoxl/6Vi4vZyGzDqJ16X4Wp+5FCHwIPPlS0kAQh69E" +
            "EPciXhbC4wM2/WLIQBl4oHgvJcJFCH3wXJt0X5FTXyGgPiTnUulgepeTsRBgn2ox51RXCLoP1WtIj2552eqSEISK+O4I0K/MCyiK" +
            "5KwRtB/SVxcjIMiel3mBYBHPHeH8QZi2S/GwEOQfitKl08G5IAj5D0m61KrYHOuB8P8QHZdSdIJQAMuEkiziYSEsQFQ8I52veOUD" +
            "mHQk59L5ipcOYNHRlo50OjgzJggl8EQ6u4QCzDwKC5j0EzmukiwILyHApJ9In5ZECGcwhXD3TiTmS9gtzBEVIvw9uCLSvUVO1kI4" +
            "fCc24Uqy6pzxFELkg/XvIs36LiblihxOQgoWynFue+78oPCw4DAc+18mM/8tmoUSDgs6hLQMq+23iOU/2I7fMRzO0/AIYPCaTg0O" +
            "o3AejqaL8dflwUHqYwqf67X0tgziErPHACAM6s36jU+cHhQERURl1DJ00S41VB994tVIqH5BQeZwf2lqnziDDQSXiC5uK4MY/pUB" +
            "/lSZ0GUCqAFOVYkIQsX5DEEqIr/qsogpCK/ICc9QFqNBzEWwOKVQw21sEABjmdgfe/5iq2+1ic2HZV5HOIwlXsgqQGKK7YpI2dw5" +
            "2wFA4Ixi7olW5kLWS3Ih634jx5wDPwWV7MupL9kl5yYHOcU8FeluVz2X/UDHKUCNhpTkz7mc1kDQkyUC6B8lhtcYNhAMJVBVJawM" +
            "v95tQEhKxRYxHzEoHYQqSsughte+NxBUJTqcIGdz+nxygLuCzrReFjEFL2m8MGqQI4C8L+mhZD41gACQLoHV+M0NqtYEgbGUTYdz" +
            "/ZoGAsBEB6lL4DT+EKyBMDER2EsJvgB/lN9AAJlIqckB4Tmf1YA3gKrtpAfIuZQaAmYUg15aGqshPAXkqZUQEvCHng0EgggNaClK" +
            "ml+tofrOawrXEBwiwiApQ6vlcAcQKiI6DX9hUQHCRjyBpyaxJvpsLY0gEpWAjZ2tByBOYokHhQqk/RsQJhHslfO5aTs/lJlcbpSU" +
            "XG7kUbsQ0VG1JDTyGHgE64g2J6Ur3UYuuUbuCjq/IZ+aPCYEZS9QJUwJ5ORwjRHOIyJHetjSyJP5R2iP0DOWbt8beWJKhPkIyZHu" +
            "GzfyuCsI+hH6xiUwWw4tjQAgUf6/BF67zUENOoaKYuQS9FqexUEOATqNKj1Z1vDvcpCD6i+BSyCnGPx8xYaucbgERcBtQxE4JIiR" +
            "pefKcnlrCCASmZwSqMnhrSGcSHjNxmWRg+AikSddQmCQQ6khzEi4A1CCyckRgyLkyBMWtjStlsOXRviRqK5c+t5ZLrWGQCTRxUFy" +
            "AO33FQE/r6EMAdIE0tPMuSIDCCgJnE85xyh3yfmQgxzgECjBwj1fdIrhUF3a2gCPACFlXpQ/AGEmVZ8wyaXUENYkRBC6LLlBiJMo" +
            "ZCthcXLkByDsZIkwVUV2ZxDq5IldqDzJ9Z0fVB7iXYxfw8nYD8fxLBgPJBzkXc6+TyzP0Syd7wxvA4FmXtMZ3i+jSRBH41dpV3/u" +
            "8jvnBKMUi5ISnmfbahFnSU+NDwmhgQA9QWmVFP9jlxA+bIoGQvREAeLlEIL2WRTstu4SwmmjEagn2mGRkiU+S0gQqie807AEMeEl" +
            "BTlOSE6kOOm7pFQ5SSmWRJGvg6ucEl8U3VO+yFc/cFJygQdZzyMEJU2QhS9hTXglvujZ0BIE5SMnKQWPg8g53bJLyj0nKQU3T+SU" +
            "H5xFCkL6hLeUlyD2nIE4AvtUcdvAeYSg+gmUUSiBvXhJQckRlFQoYVU4PWKE+QlLpEtQxZz5RAT7eWI3taR4i9f7gsCfKo60n7cm" +
            "aGsEXXgo37XnlXlg6CE+4+VwF8L+VO8Sc1ICwT+B8pKygbDLXZxyAtE/gUdcQoqFU04Q/CcCZC3BnvDBLzcQ/idCLS7DYeElBVj5" +
            "E8Uf8rZBz/LsETLliaociZuGZ7leCJYSaa8yQkdeUgqa+RJWhVt/ITuvosz7rCwLgqM8UY8nsd7uLP5CYJQn6qPKShHz+iwIihLZ" +
            "xzJWhdOqIBhK5LSUQQqnrCAMyhPFHaUljDhdSQRDiValhNwEZ8YbYVCq34PgVV8onheCQL3zQ2nlD1LRJ8/arUbIkyiPfSNflrlJ" +
            "QbsLQC3dlLA1yqthUQ0BOkhbwoY1n4a9QYCTqPL/gihBVQRo9+pS3PYbBDV54vRmWYlGPkG5QTiTiLtKCKX4tNcNxJhUUhh/TuHQ" +
            "DcKXRLcBy6nuPadG5QahSyJFfFNCpSAvKaiOAISFJSRQ+EKpG4QqiaB95ECWneO130BISXT0qoQMCl9xxw3Ck0SnyEpYFF5KkKFH" +
            "PvHFsBfEkUSScjG1QzcIQxJeMCbfkeRMy98gAEkIJ12CKub0vxB6JHBabkqoEeb0vxBwJDL0JVDCaegLYkbelGBSOOMUBBiJ1qSE" +
            "pBYvJSigR3a+BEXM6d0jnEho50tQxJyrAjEiURxcAimclh4CRKJN64vZiruBGJHAqJSwKLyUFARW4NNfOz8oPE4ZBVP/8yIaDaPx" +
            "q4RzflrPb/YNk92Lyjn7R32TUTCP9VE0+BoOtTghoFopZGku6shlNAgv6bTlDcS4ROkgCcejDZ34K9nmFeai4JZyqeB0cyGmJQJH" +
            "EemIFFgMdHso2oKWvBqcZCAQS2C0RcYcBYhAXhRKLEoAp94mg9OvRZCV0K8VuRNagIyC3pNsyeDcbEMYldA1l8xUnOoWYlMCo9EQ" +
            "6ZYXIAMBJqDVkHDt7DmygUw4OmAhmQzOsBXBUJZ6YC+DDM6MLsKfRPvpDclkcMoGwp1EClc2GZyrgQAn0U66bMeQUzYQ0CS6lEUy" +
            "FbyLgYw48EVEpkAyqODMSSFcSbRlI+Oy8nMWo9geh2yHird8CeFIIgGX7Yrwrgaw4cgVEVrlV2Q5EN4RYivJwR8vGQUDcaF7mVnL" +
            "wekaIrRIiIErOUnFKR0IJhJ5uJdCBrLiZUKTF+GqgsCQQst7zhdyhAuJahMluyO8i4FicZCnkmw4OIvfEHYhwm2QLRmcVAArjqiQ" +
            "zFG8coECcZQylGz8OBO4ELGwzPtgzg/EEV4humtcdhqak6kQWCHKfMpmKm46Ct5hfSNZxjn1LUIphDIu2YTzkoFMONqElbwanKWT" +
            "CKAQkiE5GOddDYRmAERDMk/xLgYw4ogKyWaDdy2QEUeVU5L1LWeyDQISArMhWb4507cIixCeh7gMKgpe3iQ77OOUDAhCiI6kXcYe" +
            "LAIghDbjMvaZEPggCl8vZNcPAQ+CxZC9r88r4QhfWLGPzksGSqarTSbwslTBMFwyFZzxEkIaRDlPyeLN6YYglEF4Gavs7RlOyUAY" +
            "g+iMluycSI3ThiOEQWg1ZOduOXNUCF8QHqCRzVecVhyBC56oCC1nN5l3PQoG4hdDBzLk6ITshbAVOvOHDmLKdkh4l6Mghk/jUtQu" +
            "2hZHRxdlq11OvkJYgpAO2WqXk68QkCDc3pe9bca7HgWT6pITC9xkIGuOTqFIjgI5pRyhB6IKVs7Mws4PCg/4fZ1NxpO5+ENlesex" +
            "Ldv1O4Zpck78ld6QeNa0z9+iqfhJ90ziux2jxznhxaoOrmzC6U8jP558D2fi59012obpe/YzcTinvlipxEUdTY0nPy/qaCqEjER1" +
            "ZhLsqWe/5E0NQ7hIdAJPgte8TQZf7ugWQUXCOhQJXsE2GZy5o1sIFKmguuksOhCmBIrxJdPBlx6+RRiRaDkkuP7bVPD5mrcIHxIm" +
            "jiSTwVczcIuwIdGVFDI243Zkgy+gvEXAkCdKZtPlkFBofRYd6DKKEuF5s8jgs4C3CBISpYeFIvkUoaPomUjZJpCTDggGqWCb9xzx" +
            "gFCQwLO6kyzmnJYc4UCeOFQlq/T9DNuBICDRxTmSLSCvW4XgH9GlOZJVFac/gpAfFZz72lkMvoMItwj2Ebm4kiMnbjKQGQfqVnIc" +
            "y202kBkHdNxJlg2+Uo5bhPaITtpKZipOCYdAj6gwVrZscJKB7pACikrCDm/+FM8twndEuAZ12YvB6VBBcEcFZ43OkY2CJyJlKype" +
            "hXvCf01lHDmGkpeD06VCEIMnYJjS2rnLsBsIYhDd3Cc7OcLppyOMwRPAP+lqSPYNeZkKFWReB1MhjEFkOW4lB3+cZhyhDCLDcSs7" +
            "4caHzn6LYAaRi3srOTPCacchzCBwDmULB+eWE4QZRHmqC9mqQTiDMN8m2cvl3KpBOIPo6LNsJ5dX5SI7jqoYZW9y8OqqgmDBsrO4" +
            "vEKO7nZGu/yXIeMIaPAEhFEZSVxe4YBAg+h2pcuIABHQIEqOyF4NTrcKIQ0iGDLZvjqn4UBQg9A7lLw3wEsG2h0vHxD8DN8QIQ1C" +
            "CGrJ2WheMhC8AUIavAjjB3EGkfGT7IvwWg20MY42ai5E3yKcQXSk/kLyhghnEFYjXcYmJsIZRH76ZSgqhDKIgJYupNYCoQyecBzT" +
            "1ZCd4eFUVUVxBm9lR3+8dCAzDiyHDJCDM9K4CGoQZapknFQ9I/+JsAZR1YjsDUBew4FiceRUXcg+JgIbhNfRXsZyILBBWDcp23Zw" +
            "koHsuIJjw2f46ghr8ERglZIh28nlzBsisEG0qyy9yJuXjoLhuOzjQZz7sQhtEO0AcrLVzg8Sz5AtZvHoom44vEVAiGXCKHl9x0sp" +
            "sDWvZxCd8N7sewuREFGMLZLd13Rolt6xHd47fW8RDmKZx2TOpQGhIKIEmlC9k8VQnBEEwkEss0a4CBkFt+xF+khZZHC6rBAHEbms" +
            "speD02dFQIgwvSwy97SmQ9fMrsutahEKIjrnI/So67k0FNysl6KkXM+2+C0ewj8EjpHQ1MA+Cby2ouiFvlI4Ka/BK1hqJ8VoL9eB" +
            "00gg4EOolUTGPOfSgEAPUfwpMow+l4Zi+/KyXXFOW43gDmG5v8SF4CUBmeky75s70z4glENYACVyS2KfBk53CSEcomW4BBIQuiGi" +
            "QbJQc1o5BG6IrJzQFP65Ug0sNfKYZFo5zmVAmIYozSFlFfJzE4Q0LHF37swIAqEZwjyHFDOXP3GG4AxLRO4+8MB5SQDWGhk6yQvB" +
            "aSgQLmCJhb7nKidgrYF+lRLM5bMQCK8OCrVEEjjLgiAsHEhtyA4ieKUB2GrkbsiMqvlIuEOQcAi9XqbHxCfRdwgNDu2FitzTPU8e" +
            "7hAQXJnoEmcauDuEAgdMg9ADUue5S3cIAg6RcAnyjGrjUCQnM37glQa0nY6wxGXvB/GuBYqqxYCf7vwgryzgf8LxJdUE3CFEOnQR" +
            "jtAbGf4iVsrknGNHxfboNgmRZpeNva05LWJ5DiF+02jzEYEg6BB7C92fWi+A67tdjRPm/A6hzyGFL1JZMgr0DnGcF79rtDjHj+L7" +
            "MgtjGAFNu9UxfMZHnAQUPOUu1PPZWoE8PFQwDX8jeg1yMxHKwQNFKhRp4CwCkL+AziaKJqCr9UxeAUDBPPJ1RI89hxVDYHJo3oWm" +
            "2xPt03c7fpsqH04XAsHIockXLrpbZpib+xGKHFoF4UYsWYUXYpr2MycFxazwjcjIcW8VctgBBCCHLsEVLQyOrT8uSeEkoKgtVm0H" +
            "EGYcPKQgMhN0tjgXy7DLVEnckQFCiyv1srxzDAPCiUMn82TGZ3lUEjDQyD6LFuj8KgkZ6JIjzNymDWLDlXnD+7kqCSLDlcxGeYNM" +
            "hAhX5o2wZ4kBwoJDUb6UGCFXogXBwEHTLFEOuM0awoBD9f3izVpeQUB2WeEq8GsjlFUHW5Y3IuvtziYChc6IlRSmLBDaG4KCEu4c" +
            "5UhZIIg3hGMs3B7nGTuqR0MlRKrjM4johmqu1W8YIDQ3BPWrMFuHENzQrupFRJYIvw1tOUmM8PNwUcGEtXCPNK8jgZDbkB8hfNsp" +
            "b1yGQNvKxKXKK8fFYmLhViCH54Cw2dC2t/BU9TkqCCGzwdyQRP+Tnwi0cYz8T9GKNIcAIDQ2BI0nfOznGQGExgbJUOiKIgS2E4nH" +
            "dOwK9SdCXYMn/0Qr0LPkt2AQLJyIPFag4IFq4cyTZ+zFTmcJD9vzl6tAXDUUBog2X3l9T4iohva7RROQQ/dAGLUy0WnPzV0hEDW0" +
            "Tyz0UNn59hdhqMG1EO1G5BaEgjCownfHcuhRiJhW5tGZvGMHthchy4jWP3nTcAiFDGYfLqHqCaGQlXlb4/k6COGQwQ0Z0Too99Yk" +
            "QiCDgiw6pM9PAbr4E50fU57MQrhjaH9edRlmUbwx4fuq+XkIxcOg+E/4llh+CgpikXPubOz8IOasUjS3v4/DIXsYzxbhwTD3DzNF" +
            "wXTM/nunnYhDTInytx984hHH0kzf0Hqccw8cCmCPr2bm36NxtDxC5g+jb9FYwiK0jCfDIn56oIxz+otVyRWc/l+2fkonoGLaurbj" +
            "QFTIE3F83bYsonuEQRT7XVdjLb4Eo/l64jOauZbL0+xT0zxsFnz2wnlsBFP3bTI1g3n8HMSDt6doGE7oL9/HyZpWK5v2r+HOdLEf" +
            "tPnXcOhF76EbB+/TjDfaQRyuv7bb/+dRMPjaDWZfw7g1GceslfcWzbXXIBp7k2Hwk313/5ODYPAWDp+iaY+yTRy9hmb4LRwldnyr" +
            "zXs4C9zBbDIaudMw5eDN3kRlMIrCcdwN53M6wLk+WYzjXcJo33Nz8voaDo3x7qe3n/h6MArHw2DmhN+D2XDvEwn/e9GAUueE8zDO" +
            "ImY4WXweheT1tbWYBXE0OZjydYPeYjZ4C+YpKdstvgSD8PNk8rU3mS6myUSvO6p9uL+5v7m9r243HwWv+9Je0ZoecT2fWB3N0hnD" +
            "9D3bMbRDltlqTJWf73bsnv9gOMm7VCmyH56tU2+tvuxbtv9A1WnP1F6y29OG9NPtjue79sPWi8e7aNLvtQyr7XtGl47lwbAMt0Na" +
            "mW11qj181yBtwv359JWdxulPed7oaJ7eyfeK4ZGum++VP2wj57h69vPJ5ct45c8+W9Djr7QcrW1bfk9zPOqo6B1t8+ryUdt4Itnv" +
            "kifbt/seM7aP5MV/1hyLLezxzh60R+Lrfcchlv7it4lFHI125voO6dpPKRPsmTD6Dh1/ymLE0prmEVbZbkaHdbIpcxAsrUuHQiWJ" +
            "8lbfPdKybdpNxkCUH/yW4R7/ZEdzfd0xui6dr4e+ky0sHeLYhu537RY5MUeGvjKbft8ymf94oq27lGunb2XNHX3+ZFAF4Gle3/V7" +
            "/aZp6Jkf6vZNz6BSbvHL8fYEPtiOb5stn+kJQpeztczE7o+n55Cn5YhNu025/5nO24Omk6ZtP2b24pC24VKdRdUd66RHQ5oj7Z4M" +
            "uorUnJomNacGXYcWHb99ihvpkz4dtKbrpEeZ37bbJvE98sk71vrZ1yixDhUox0j76Nm9fu9484TT2Ap4hv5IPF+jIpLNQEnzRLz7" +
            "vd0lyJrHpLVDdNtJNGmz73n2URpZywfiOIn+oMM9zcnuIx0unQNH82nQ4j8bXodS0CJ2ZmtP6y2FjvoxnmNn26KDVvTTDxplOd8l" +
            "2ZNNu6eM33PsB8NMZpxOXtt4ONWYTbNJXSrTP7Iim2Zuv+lSae0lS0is7InY2MANox9tyBw8P+ngyLQyRtc7jm3ZLuOCR6YBNOdE" +
            "4zaVJ8IYzPGYdbEe7BOc/EwVlOtb5HnThrHMssXan698mYVhaxa8Tsa9YBa3qY8WNCc/mE9pT8NxhtdC2zuLaOyE9L/mbxku2Cv1" +
            "rMLZTnaj8joZDZvB625D6hU54WAUUK9nSNfg0M2k8aC7+DwfzKLpysXadn4G1EkMB3E4bFHXLolD/r09A3tvU/KocxmHs4yQiTqH" +
            "0ehnO3zPCCoq1FN8jd+ynsxjOmXR+HX1YnboljZrUW96OZcHa0BH6n+Lpv78BLF0svbn4mDNZ+E7dcDpgJgjaYypq90NxtRRnh3t" +
            "eBw/BaPFQRTJzHjviUpFjzpmlNNa5NM+/ZWli3eiBXM0qfvRpSqaygpTxVa/e9DKZFa6TbqUV0kr5f5TzxMfMbuRZ255Eqe+ltFw" +
            "89nDSaJxxjuVhTldweFzFL/RuIuu+PyQX0dUapqb0Og5HA0m72GGf78lT+ydBypT5iSmvPkzDTv0lLOPxgKrl7YEcTt2uKve1e4/" +
            "3u62p7FPNN5rVa/vf3XdKiNEOjoUaxJHX6JBEgcl1Hqz6HXFdrtN7TieMFInTvgerfTE/nwkgWxz8ZkGUGDy0klLh7inAlYP3Wk0" +
            "TrRUEpjuaqD36DWN3rTB1/Hk+ygcvqYab3dd181oqBwv5nvfWMSjaDoKfoazbjSfsylgfxlmaMZx+N0Yf6MB7GT204iXLDRejEZb" +
            "LX7EzWA0mkzGK4YI6CwYq4zI1re25jz5Tr128+HmY2OrALQyXszmCU+9h2lu4GuUBPo3dbqOdx/qG8jIynQyigY/9bdwcCorMJ18" +
            "D2f9qbeIJzhgnc7Cb9FkMSfj4YgG7K3F+DU81GuP0Wi0nqp/1HZkdULfmMe9KP4Svb7FB7LsxuGULu6rG0/GqQo7FN7pLPoWDH66" +
            "YcwUdTLWpaOxNdBVhE4Fu0el93BZZuGXcDY7YOjVz1awnIbNo3mYmiYzGL8ulumXSjTcakBpHpIxW92DNB1Lr9HRZqvmVHF55gv1" +
            "lMw0TdTUWqkjUjlU8fHosxuG42a4Lf1bqxSPwmT6Z4loVKajnUfMD9hXMLsvZyRxqCnTBjGdd8abWa+xBsNhRJctGK2eV7efrpQD" +
            "k7fkaWPzdDJavIfN18Ti1vZ/d7/82Pv9ezCnvkUynvBQsr+nKrpJV31rLVCbLZp+WU92GjDR8IXlCbSdBCflwskrncN9DTWPXqOR" +
            "x2RKG7qL6ZQ1yf52ErLvfFIfBeM/KXvELtVz+oT6V1Qe9ztoUcFIfqKx2Z9Uo79Pg+h17FertcpvyU/u++RrmPz9181bbNHXn2e2" +
            "bxSuM1wr6/KhVtlp36EKeP3O7nr2tonfMPKeB5a8mG4xs4E9TCbDdJy7zbxg/jWl6JYzVb79YY3GRYbZSv/NwqRq9fZEF1VBXdTl" +
            "d9EQ38XLMtvDQBplzNLO9yVM0c73hc/PMqvgP9h2i3bQED5B+x0In6H9DqRNEQtrWQ/30uZo3YO0SVr3IGGWuj2TeMR3+oZFRVnG" +
            "LO31IGGW9noQPksdYvb8B8cgFluFj8LnaO/7wmdo7/vC5ydJc7FEXpqgr1bFK6TDLoTP0mEXwifKbnoa22Mx2oZJLUO9LnyeDnoQ" +
            "Pk0HPQifpR7LD1O11zE8yq6n3LC6iO+fmCEh3z8xP+d9P/HHu1qP5aPbDnHpKlRvhHNSZi/CuSmzF+EclW7nra9vpn3cCZ+vjD6E" +
            "z1ZGH8Lnyu0xM8HS/SwEOiV81ca9gB5OiZ+YHk4J4Lk9eA5TgitTUROvyPc7EM5L+x0IZySWkehq1C9burHJtZSnGEpkN8KnK7sb" +
            "8ZPWaztai2yH1+J5K6sT8ROW0Ynw6XqmLNygytBhduOUY14T8PkTUyTi8ycm5/zPNzXPSwzFBymTs/m8lMnZfF7K5GwVZ1Rr4j2o" +
            "wy6EC9lhF1JELHH2fV3r9jSjTbupiw/wsruRMmGH3QietKavOcTS/K7GSoVe5HycUuJ6DtEeRX++aVMvfOkXbHhLdC/r6U8LLoV/" +
            "flnbkgT1cj5O/zAs4hJ/WVu+dgwkdbfsJtlv87UyOmlK6oS0X3peWdPGDhw9LjuT1IXF6t506QStvi9Xcla9pMwt6evL0lPZpPSt" +
            "NmGVl8s/k6ohIn5ddj/vk56hy+qDcrPm+eRTz7Qd8ZQkgmloFqsd9rzkNIgkXl73JEcw15+nMUivs94iEN6NxeowvdVen+jPdzR2" +
            "2JMQq16t3ctbi3U3fr1ar0rspxShN0mbWC3NeZHvw3Rty+uYL/7qCIno7y/tinRh3LFfkj4uVxAdrdk0PLlisupDpoikfcj7/nLX" +
            "Zi2CstZj2Y9rfJJiDbc+vxZ30X0k+VEqdV3SbRLH7Rg9X3DQm9mH4Ig3sw/h4W5GHzcl9HEruo++ZfzZJ+vSHeHrvfd94Wu9933h" +
            "67z3feFrvPd9CeubHGBbJgdEf526UI9CvQFjboXf2SuHx+j3Sxa3yitPr/res3WZPyvIr93fVUQPzP4cB9H4dDWlgmGtak9Pb/7n" +
            "GNXyPzeFrMG3IBqxit1mMHwN59Zi93xPZbCYzcJxvDn+9DCZtdhJoGSk3WhE/70qLa+wsyvrN4frV+YPs8n75qXD2vFo/sROHS1L" +
            "Y+dHy4xHadUtOwy17nl3uFstlp880XBVQr08ipFVhv0eTJMxeYvZeH/J2FminffZ4YnNkYZf1lxQcUiXHf9xEjSDdXnyPEyOQszZ" +
            "eZnJIiY/pqPJ5qB8bef99dnJ3U8MWOVxFIwHP52QFcQP1kcdtqqI6Tj/exHNQj94Df1XVi2+xTCVL5PZ52joU1omcejvHpn4LeMj" +
            "KUMMfvrxIp7MomCU9bXp4vMoGvjTcDZnBex+NP4yyWo3eAvirN/nkwH9sv8lDFIAjawuVt8eBnHgx7Ng8JWdXthuOY8DdjqHtg0Y" +
            "D6/GsZKBrQl2SXdnXpMT4d4BpBo7nbDk3eWPm0MEITu0csjak9n0LUiX5D9/b/fIfMPdPpe6sRUyssNhczKfh3sHaVZtusEPnmbp" +
            "oZ9WArMw20ZhAE2T6vblAzIers7l5XhrqcIqp99Y4T4cHnBwWdk/oRy3Pudw7HjCYctUV2V8b32wiOubjJxEaT2GPxOVkvHFjHXt" +
            "ac/U/9tZ2eT8NnkilpdOylbz7ePK6/YP0Tiav6UKcFuOW5pBDXdyBHyHz9Pz4+mJW5d4/d7O0wd2+rDmUw1k7PyeFsg/U8V0+CxF" +
            "csh+lr73oDndw2dJX/WMd5izceznjPbpwcnloA9s1sMK5uNfO6+w8/HJsNgIvZ3vJZR0NBq0al7GY7drPxKftNu+pv/ZN9gB493R" +
            "mObyJLZHtO7hgDrRMCRUJw5Gk2k4jIJDjmItXPr/5iKOlxp6Dy4mmEcDb6lSvZ/T1BIx+ruUOxKO+eW3it4hmlf5/T8VdhTTtx8e" +
            "2Enw36t//1ZxtSfiP1ETwxJIvzdqN7Xb+/rf9IEfj6jSXh5f+j05vFQJEr7fOUs7r/ye6K3KXtNoJTO0V/q10eqs1u+VcEwfj5Kj" +
            "Tb/X6H9NUqux+k48YQqXHfqLmXT/Xv2t8mPKxvr/AZouKHg="
        val DML_K4_B64: String =
            "BQAAeXp42uy9f3PjNtIu+lVyXeetOqdqNiX+0o+9f9yCSEhiRBIKSNqjyW6xHI8z8YnHnrU92c27td/9AqQkiyQoCSSaGvjNZiuZ" +
            "sUHw6Qdgo9FodP/74vrj88Vf/33xdPvP6yf+x4ev9/f/eXdx8/jwy92n7Pnl+uUr++nFT//+28Xdx79d/PVvF1eEBl42RyHOvNtf" +
            "rr/ev/zt4j/vqr/30ergrxMcxuIGXx/u7z7fvdx+zH65frn79PW2/OuX2+eX4u35nz7ePV//fH+b/Xp7/+X517tfXgSti5f9fH1/" +
            "/XDT2Nvrr/9+8e7i9l9f7p7+KOh4d7EBkn16evz6hdHx078vcozsT39/d/Fw/fmWUVTDzXp6d/Ep/+W/L26uP3+5vvv0kP3y+Pgx" +
            "+8ykvvtyf3f7VPTme6yDaTYw2KvDNLj4q8GfLQaBP42mCY6TDKUJmeMIU5TgLCBJguk6S3x3iRPWzYA9smk4Re5yTkkaeZlHrqKA" +
            "IC+LSOLPfBclPokyHKFpgNlbfzJen3JRuEL+PMpCNngz6mP2eJzO5+x37Jm4/AqX+mHMepqlDEO8IKu9PpuaXfqxz5pkfpStKAlJ" +
            "FrsU46j8hOfHvJ/MQ36wzn5M2c8qr8YBDnHE+mZ/mNIDAhU/zJAXZ4t0Wv3dAkUu9rKEkUp9FFTecUmyBUaBH83Fgs38+SLJEsaU" +
            "S6KEksrzsyRlcoZMzMscbEWEOXIXKH+SC+JHMyKWYIFWq3XmUTQnW86maZKw0RCjWqRedmkIfmYKfmYJfmaXfxbxT4NBjeZYDDDC" +
            "V8UYZfE6Zt+ZuBWJWC8Bm6gMfeSxIVmllPUa4/LbGFeU+h7OpmxasJHxw6YGC5S4C0EDikM/8jA9iCZZu4TTSVbpKt7OtwqR5TYU" +
            "/5j6dDeQhvPOeW166a+yeIVdNoeKD4FQhoBPnJn/vtxrc1Mym5Wbvl9lCWH0vk+yAF/i1+mV+STOfG+GCnBZQn32iVL2+4vg9vfb" +
            "+8y84O28gkTeN6cpi5fs3YyclPXO2lqDolFO5LFGFF8hylRJyqYBIyUhSxxlKGT6hekdRsZemxkh3u5X5mCw/7s5CUq/478M0QfW" +
            "I/9Ci6HaiknZX7MpIVyZkShlaJzB9scenmGmAb3td8E0ZuKvAj8nwdg9vcgx+zOm9FiD9bafn8zJoLFNQjEblyCfMN8bw/Fry4DE" +
            "jB+XUA7R2f045Pyx+cY/FD4E10+3D9fZl8d/3j5ln69fbn5l//7t9skoBqX0SN5ZhlG8Zg/+xTIbGnCIrMG44dcRoWGuvP5SB7Un" +
            "zXD3y+IBETF7vNQb7fU1+H6vZcpWF/Zdb+eo8cr/lR/F7Cm03H6nhjkc7P92R6fBf1yeriFh72Yjmiv7jGlqthqxWTM43M7zL/0I" +
            "H22GEU0WF38d5fPzYEO21s7Z8JjG8FjTmc9FOd5lwNcN1uN4fKxliBM+sIZtH2sZMf1arIlHRV8FKP9oj3caLxCzHU5Cekm4AXMC" +
            "SVfss6WnsMRmh3ekHUXUZ/NyNzUs2xkebz5Fse8eYmnTziVhSKITGm6n3Gmvxyv+9sOUbpoGmJl6HqJs+hkj84QH2H/wsVHYNE2j" +
            "rXwFxWwtLoQhUWFOvapUbpwEKWamEs2MjX49sbkp19zaNfe5kt+YgWwaMi1HsUtTPynMPuJtl4mi6cbMY6ZIXPq5H10y039jye46" +
            "pyRiCyhb3QNuGvNVrhg5a2Dyb8J0JpySnMbBO4PzM9h7bkWu+AzesFz6aQ7VYz0HAXYTblCYo7wR++S4DZVwA26GIk7FzA/Yl8As" +
            "7iib4n0TJMeYP8A0Z07WvoLlhsh2Xc5bbVbAfNUtzLDaYpi3Yw8z5kL03g/TkLPpr/gKb23h8QU1ZTzXX2Y6myZ8Rzf3Z0nFIn5n" +
            "OIY9GtqjyWT7sh8I0+0es3HYnMQxZqYhdvkKNrQHg1KbwA/9ZLOcvv6UPcNsGjcXvrBK8sdzyrcNQ65IuBW1m1MbPVAxixsau0yW" +
            "FePfQ3ztNe3mlsXnfVqvuy/2tOYbq6gwiDaUG/uDdtoj5mZ1Lz/CLdZ8y1jr/cS2vFuzsamXFvuu/WENc9MxQ3O8ew0Jp2zae+Gc" +
            "KZ7II2yBxpf+5kHD/J6bdFwRpfk3wbZo3Ci+Ysp/6W95SCmzFlyujyNm+8f5kOyboawfcas5DrnNOGj4bW7JVB9l82LJNioUfcgn" +
            "HYmYWTrNdync5DmhMX6/4m1Hw1pjj6RcR7GNYv7fGdvc1l5hSD21eZdTf2ijE/iOuzDVixeYJ7QsOm1oV8U7GDnHmrIPbfsRHGq2" +
            "kYUZJdWGmG8X43g36DXOrJMfaX5JvjHZSTUwhiND3GbTxWA8mBh12VeEMouNz7xNZ9aBFmKmKWYq0OUqtiaoc0Lj7Zyot41dytal" +
            "TW9G0683zxtOndXiFQfHftOkacw3v94OQ/0byZV94bWaITchfAVje4N3TBGw/wz4nvunfG12ih+wn7C3/DQp/veO/eTvtZcm7LPZ" +
            "/eTApCm1Oz5jePN8s3z8G641beKn1rD2hSfb5ajw+WUbXyAn6qLhN9snuEXE1uKL164Kk2AHYb+vpl/xzSpbCMyBMWYdeZhO+Qqf" +
            "z5ztFm+crwXFry59D5NsnnKHTUr57vDi15eXL8//ZaH/Mmfs/388fn35+v3Pt+yPd5+Wyaenp+DD4JnvlLfWH9vGoq1vcydhiAP+" +
            "B2GXdw9/4S7Xvzzc/vP5e/6n+8dfXr6/efzMfvfwibexZl+un64/G/9leb8+fmbvHuZ/N9nfje1fLPYXc2Bv/2qzvzK7CAX+h81K" +
            "j6J5yha6bQOHNZiM/su02Au+PD6/sP9YE8POJSk0XfGt8u1NySO104Obb5PNBLZrzm2Twg1TfKz7zdisIMzgo69+GsMWtNi3A53y" +
            "78ufmPPa/yViD3H3Sv7fOCBJFqVhGWrRhlmSpd8Xo77fIv/titlxub8kt6UHxSe7+/PmL9u/bf+6+/vuB68/yV+z0etu7sDNyIzv" +
            "FiOuBguXMXvph0L5lh1We7uOV/Nlu7XCiLJB4n71fBjyDVPF92CaB9tNSRxzc/lgo+1u8UhfGweFdbjRxjlhHMZfOCYOd7VxSrCv" +
            "91CrjUNi5BxqtO+LMA8j2/gihgcbbd0QR7AVLgjDPtho43443Cb3PDQOT9Xr4DhHWm4cDsaxdtsNebOcFYfD0TcXvgZrcKTZnp/B" +
            "PtblxsVwrNmre8GYlJpyvVZsL5DnMUUTJIi1sQ60YUquUFGiBvmbN73Yo0ON8m4q1L42KStEpk03HoUF37Rc8n36q8uh+Oqywom5" +
            "XakTwrUR5Tuf3ImwbcVPkQRtrOFeG8Hvf2KzJX8XezzAaJ5yKUNS7Ih3fth8jr62KA6k4oWPA29fwRXq7bUdoyJ3AoQh3XzLr79j" +
            "2nzKxGUqFSUJcpfMrsEz7mUuus2V6l7z2ss2jq1c7ITpMO6jx/kBwKV/yXbR7xOKXheFjYQbn8PWmc+2kFHuo/ixeN37zfHT1ou0" +
            "xb/bFG/2gfkidWJr9m9uOrCddEBwFnBjJpsHiG0aij+7iIbcxAj4Cs7mBZ4SsuSalG19AzL3tztx/lbefkWRT31mXfHFmu88+WMU" +
            "493JHeNic+Y3Je/5lOWOB9vKFWTekBOx22XXWm7cTXlLfoa0sfJQcSyD1vFGfHGDnW+ez6m5t6IM/TwNNg4OlBQzzhzZQ6dwsbBF" +
            "k5s7hauEREzusNKJP2P2YYD8cOfDKUyAeUCmTIDc20VTtg3bHlIV5uGINyFkHuDSkVqW8GOuKQ7Y5j9Z+PG+D6E46Xu/Kr7j96uy" +
            "bbT3e4FdVPv1vlFk7/2yrAD4ILJfvR6L5dO7Yg0Y35sHmm2V9OFWm2Xe+H54qNF2mT/YVbHKH+5pu8p/f0jA7anDwbftL/KHW27P" +
            "Gw422q3xB5FtlviDPW1W+MM8FEt80Yaph4R/crkHlSuLPB6ALTnG6+/4dn3vV/zAc/cr7hXY+52Ve5y2v93sqvef5b9kqpFtr7ZH" +
            "4Nz7626OUtmzxYrED94w333hskN38P2If2ahz3qOCfsI5xStFgc0E6FcHXJlXFJOTPm/HgrEVz77DjYqhKvJS5xrbHy1+XrLe5bC" +
            "A0gx/11Q8kuyT9PN50ThoS5WWUEPFHuYccqkXuUaxqs6WCme8YN+NnY7aXJiY7YHy1dmPlwX+fZg74e5Uy9/OklpviEo2MmXogzN" +
            "knxpm+Wbx63S5K7fYveV+kF+YJIvT8V04bvv3NiJ/bkfVI86TY50Ex+zOWTgfgCuUuJ8B/KTxRokwXRjZWw0JR8FvtUv/XD07qLY" +
            "LU/Tab7vfT2eyI/q/s5/H/vJZovDt18LHDC+461K3v81++jW7FfZ1YJsjxjy1t5m1S3a8h8VDoeNdrb23lP+Za5XZ2xRjIs9/q7Z" +
            "FkiG3G2MkNX4y7yXmHHMBNzSXYbPn9gGCfH30u2BTtOvS8BeG25HucyT9dogXlFulxTomKU6zzFe4lJfVzhfx8pT8wrjZbANyeFG" +
            "BN8B809rcw5SOEDe88U7yDuU+zR57N3Xp6fbh5s/ylFi/77I5zx/9sA/3FnU+C+z+Cef0rnz3Xpn8f/Y72z+H+edw/8z5P/kf+D/" +
            "GvF/8j/wf435P/kf+L8m/J/8D/kriv8b+f/N/P9W/n+7+H/epvi38+f/pf6fW03Bn4P/P3PwmUr4eH13/0d2//jp7iHbher+9O8L" +
            "HuO52sZDxvmPNksx2yUSZmDgYn3YKRfx77k2mmLc2CDf1BVLrnGkq3xFLhbig012vRU2UmNr84QOOfwZSqPGFtbxTuzjTZxCdPYV" +
            "Xbye4zS3Pt7h8DTZqod0h4bpWH+mFPmFx/YIwlOGfG8UT6TPOGHMhq8DckyQE0bDOGU4RnuCDA9/CuYJ5Fly38IJH4N5Am+mLT0c" +
            "pnPid0iR5/MdX2NHoxPwjRV/GNbgVAVw6lBYJ8x664Thsk4YLsuW+hROGE3rhKlujVQPwuRUjXjqINgnDIJ9wiDYp6wPJwzC6GR9" +
            "ZJ8wAPYJA2CPpb9k+4RhGEsNg3PCMDgnDINzwjA49sl6aB4hSpbNPZ2g0ZwThsk5YZic8Wlm0Y704zNodEKXoxOH+ngbR2bunzAJ" +
            "T+lxbKg2j8yTLZVTp/74hCk7tk6Q9YRpPbZP6OdkDTR2TujthOk/HjqyGmh8ysoiZxmNT/gaxuMTJD7li5k4p6mg3Bcd+MG6sdnk" +
            "hM9govozmJzyGdhSymhywmcwOeEzmJzwGUxs6Qk3OUHVT074HiYnfA+T4Qn9nPIBOHIjcMIHMDnhA5hMpA2KySnfw2AwUNRIZqor" +
            "fO1YajgUvlgpc9lqgSgiC9aIn11sbiJuzkK4c9GY/P3dTw77bx5ryf9gsj9Yg3fjPLYyjfwf093hyU/mcPCu6DfB4QrHbNvHWw+d" +
            "zU/5oeSM6z/205G1bZuD/HuO4OPT9afHh+zL9dNL9un65tdr7uf++fFft4V7a3M/tgC/iSDnR+n8kCe/Mi0+Xi+OGC7Y7OWRYNmK" +
            "8Mu5F/w/29g2fgd8r3ez3DtfcHgYAo92OeV9U38u8TJb/DIerXPKy1b8iis/cjj5hTwQLvMjz5/jiKTx62u9LEZhSpG//6Mf/Cg6" +
            "BUd+ntmb1EngFrfj6+8zAN5kCt9kArzJEr7JAniTLXyTXXmT1IfG74bg926QxvykSzw8zuFvTeYF5kkvsNq/wDrpBXb7F9gnvcBp" +
            "/wLnpBdIDfJeHgbx985/n+e6+PJ099+32ZfHx/vG04lNbC4Pt0J0TtbBRsHyc9UiOmXAob42c/m1uYMtEA0JswQON5oGyF3moS1H" +
            "GlIUJ2iGqH+k3ZKtMa/fY1OrVZCG0zyo4LAIKx5cvl7Fx9ioafFdQ8Oo8EbTGPFECNV2lR7nZBr4Ua2VWQEYxygWNKt0FvnRD6ja" +
            "aFJuU15ydq3G5Vavq1Bjk4CZIr7HTYxqQ6fcMEzDsDY/huU2eZDDEelcQpY+PtLRJiSy0siuTDIyJe6Ch+jVhLQq0wxF7EMh5Eiz" +
            "lT+fr6coWh5pFyIaL460mafMcvRRDVllSsz5/dQ5T99Sb7hVKDV74E+N8KdG+FMj/A/UCGXaFhjTAIsm46SsO4w/tUbfWmNwmtaY" +
            "nKQ0jJOUxuQEnTE+SWeMvh+U/mcc1yFHHmnWKfYJOsX5RnVKVZu/ATPD/FNV/Glg/Glg/GlgXPCkdh6Oj5gW1p/64k998ae+OL++" +
            "qA7kOYwH+7gyWEb5/doqLqdKWxBgGi/zm0+VV1a/980dpSoddlWXfQjrCqbaGaHusSZsNPHsWCOerzFO8TFQ+cXFH1OeAOkIITn7" +
            "62Ov5Z/IAl0tj8qAVgkSfOQVeFeEePmdtlrDyjzy0FW9s4oEcYJxME2Dmlo2Kt/VFaJTRkyt2aiiFNLQz29FHpOCn+aujynR/K4a" +
            "v5V25K2xH/CL7BGpK/AqKWyi0NVaQEvpk3GOfzLsS04EH6lTGVT8fhUQWl8Hqu2mZC5oUvY1bs4i/iM4Ws5u7q8fJM+X93Ps5cci" +
            "/ECkds6VtxKeRZoS3Zqnd2tJdGud3u1Qolv79G6luN2mFjjQ/65FB67bv0aK+/avkRqL9q9pNTbO0dc4KsZG/jWtxkb+Na3G5qTX" +
            "yB2i7r/QaLQK91uZJ7WyTmpln9RqWG5V4uo0F6+GUja0Gh3jovSR/k+kpKHV+ETinGLpv/39Mfv58fH55fZps/TnS352f/f77eOX" +
            "6tK/+5p3HzLPxZKnnmc2yWscBL/NTVZxTrgf8fS8MfY2mX89HLvswdJvtumail+9Zll6dxHieMF+tIV4c/31/uMTs1VG3//88fqW" +
            "64m98IpRk/I5Ea7ZDHebicJDIU+40gxeFvM412R8GD5fs9Z31/elcUgCNx+DLWj+lmz/0OddWadvk9fysKdtctrXP1sX+5kUX/vi" +
            "QU+7/jaCcKrmPEMDyreQTHheZyIgV5sm2S6rycX2J5tsD8Yu/2CRdo5tmAe7H21ydpTF2PzOGLCethVLGtDthlGQAYg35G2q7yh1" +
            "sBkdzvjNr7ykzWQ7LEVdgn3BE59nn8iD6XgA6E4enhwr/0EdbP6e/He7p4QiF00G+Yw9aXB3oVR742kfG09TOJ6vc3c7hrUhxft5" +
            "a8rDO4AaXvOE4TUPDa/ZbnhNbYfXOjK8xYgd+14dqAG1ThhQ69CAWu0G1IIcUDYkeV2qL9c3v+W5RrgfKCmSNw22uUd4+novdXkm" +
            "FB6h6K/wJnEMz9/3nieHv8zzcbMVeO9xQ/C4WX2+1MGw0oEIgLG50rvXyzaT5x6S/EC30psIj2HWesuzmpc6y2+AljszBX2NyrIZ" +
            "FUxWpQtLRE8FS1GjYY+gSh+2oA+70scmg9yePNVeHBExTqWbTcq6fSyVboai6XKUXX4lvdzPSMhtpR+rItS4NkTjBjjH5k5+ebvc" +
            "1URM8zGih/m8YV19uvtld8uBWT9FXG2eDNp4t+8oRwklO6fZjyl7MzPF8kZiF2U5/1XpkRzczplqCp8q7rSUn2ryN+5dB2qClnvW" +
            "d9X4OGW3D7xC38eLv/5yff98y4i4u/6SO+NKqUxKPonSVjo3WTcXffgVHFqUosBhkWbjncmzgBc6mf8ifzZPUDhlPDLYNVdEU+/v" +
            "9u+J1d5kOsa7Ii2n4FWFe7Xujmh8VSkLyuDQe52B8W5ThETw4vyhWvh442v3r7eaB1/Lfmu8sxoFXvHMbzz1VfndowPv3r/S6bym" +
            "ySy/1uLiGoNGeT2fp+vy8iXr7uEun2B3D7/fPrw88nqNvNDi869Fjr6bx7uH522hMb68FSvV883T4/09X6f4VHy5/Zz9/PXh433d" +
            "JTzYpM0p7sUk1OeZLXeF696VLl2927++vUW+13nGrQqfl50Jp/ykzF1uPod3F5coSLkKKtzwpfeXrsCyTVkaJ/sA8mS2ySJboKmf" +
            "oCRndXsxTQDBOA7BrkBwqhCKnGVlEOE6Tnz3FYUxOAjDPA7DqUzo8khwZYyTwxgOM2EdhzA8xoTLDNt1GUR+4XePB6f8gdVg2Mdh" +
            "jCrKqzYnMJoHuAsXznEQ45rPeGcscio3FwBRXnKuhCRPOLoDInr78PjbJye8fUFCXBSWLb2/OGY79P7R0fcXR5AN7zc375/x3cyi" +
            "8m0W6Z0PvX18/O3GCdKz6ZAw3bSnnEQvmxx/mVl7WXHAyFPbSwtnHFd5pnWCdGxDRH32tdWlzBMD5KljDwM5rvhMWyB5iAO2hNVl" +
            "z39y8IXHVZzpCF44x+uYfUJt3nhco5nDA1zbG665quLBEiV1kockHXz7cUVmjviCfc/rk95+zL5+yYrj2eqam6fSZlt9XGJg6Lwz" +
            "t++tdZENKiaIaK22D/Zg1HsoYnZ2zzsHnzcFCGrq0DzYhSWAUJ/v1sE+bEEfVb00OtiDU++husyNB4c6GNY7qC1QBzsY1Ts48P2b" +
            "B/sa1/uqzW/7YA+Teg8148M62IMhmJ0YB6c/L5ibHqLLEPHi36d3I5iiCxwEvErkB3x6N4Jp+gMz7iWA2Lnlfv/48nLL7XX29V8t" +
            "ckIomTIVE/iJv0k4x8fG4Z8NT39aNCqyGmySGRQGoSAD9Dthjoi9LDLvrHICBzECy8rnl8lBDEQQBAmpjSJbdA3OBusB0AeAmDkL" +
            "Jk/AapqnAhHx8moIbvdfpXSeDTTkaUhNnijWHArePnLqLy/lDeGk1DN3n/x+M08Zy1A0vF8ofQ2AkIwygtdpmT1/ub3ZHLjyius4" +
            "2kRf8mPYQZFCelPGvqiUFfhxHgjLushzNmf/zCs/X398Lvwf/MTs+fbm5Y59AdOvLy/sP2He7ipvhz5mPzz+xtrkvsnrj9nN4+P9" +
            "x8d/PmwdXEX6V/aL+7vPfMvLflR2qvC/f8xe7j7f5r98uv3H17sn9uHlfX19eMkraRTeFvZZFu6b4q/Z9eeiAXfbno7U1AapdVak" +
            "/+E/+3z38DHP4f1T2Tu0rZyZ68qickYtPCd3uG7b5EnT8xTl4nY8CbSzbVwUt9jkKT/S7fpgu3f8n/HuuLkI18to6lfbW7s2myOJ" +
            "bWmXvIoJ/zyef338kj0+MTruHj4VblBmablF9Zi/FH7QokxCsl5xj2PRAy58XMK25q5t/rXmv25sbO0a5/Tk+oB7WuMNAXHzo/bu" +
            "UZ7Sv6H5rrWza/1aFfbYM8OK1JuzrKbmo13zbZBIVtSRaHpgvHtgW5sq32kEabwxYUUPTXYPFZnst0NLUbSsPjTYPjTYPUSuovrg" +
            "CdrlZbKaGBK0Pzhoov65qKc35zV05MD4zDTNq3itAszrHvFDu9N72FQfSI5NR8GjvDpJUVLpNKDiSdLAgXAGNtF74pTYHLTuJGRq" +
            "4eXX28/XL3c3oiRQaLXCPFQjrxn193flLWyywMwU9nehEH8vToGpv9qWo9iqpF3L16Na7hfIT1fzdhy4xLsK10/5Z5bc+80u77fl" +
            "3mVJvEuqYxuqYweq4yFUxyOojsdQHU+gOs6df3s9nxbY6ie8aDc/ZvBeL3nwH25Kk5dOGovrAbtHArL0D7Q2y60XeQhJU2MrN+Xz" +
            "z6ws4OGI1V3vM+rP58fw86CDEqbmp5y9u1zOic8Yg0bhmx+yB9VwzFPeZO4/VXqIogQlJF7SY2TwfOoST+4RYks9uM+K4cg8WaZG" +
            "5slxM6nYXyaLdeTL83P4yQP8HHnlAX4OP3mIn8NPHuInWC54Zb5j7Iyc0587xM2h1x1i5sBzVV4OKBbzmGLBLskiQj32wCwghBZR" +
            "nM0KsoRy7+E45H7UBUbeIY3pND0+9eds98dMuDghEW7VhUvXMa8zeOqzrzUtDzxS0o3VqJjKYJYiY4zyyw4+apYfHZ3+pF1+sjw8" +
            "x+E2fl/VSJ7yo6NTBBU9adknyCl6cDg+QcwmrM1apO7RbV5anYPfmXV0AW9hfyQLQk+3Py5RsFxT3NoGsY+IIJxF+6v0gb4dwL6H" +
            "gH2PAPseA/Y9Aew7D+7Ngw+fHr9++ef10+3FXx++3t/nQXh8n82s8pvNRju7447M6deb325fssdfMsyjqrKXx99uH57Z+3++u7+/" +
            "e/iUfb59+fVxE7R38/jwwhvlT948fv7+0/Xn2/vHX16+L857Pl8/3F3/+vH768/X//34kN3yHvMO+akz35Juax1yn1fs7f0ge/7j" +
            "88+P9+zn/4v99OPd85f76z+yHC3/2eT7Cd+7vFZIzCl5uObO2ovibRfvLjbNeWOmV17++LL3W87azfXL7ac8buyni3//7YK7af/1" +
            "t4u/fme9++5vFy/Xn/if/3bxtwv+1y+3TzcMPf/Ry9PXW/6jm8f7x6f9NvkP3F+3P/oP36LfcG6MkWPbgxET5Pb55unuC/da85G9" +
            "ffnu+ruC8e8ef/kuZ/y7HePsL09/HBqV7B+TG+5EyAf30Nj9evfx4+3DzrF9d5O//vnl8ek2y0/y+U+yxsd5k9zvibNt5P7Fju1G" +
            "+P/4ev3wcvfyR74GvLt4/u0rs/WM4WTMhiIfsYuE/ec7Y/Dd/87H8//9bsz+/f/9n/xzqIo9v/2saBJ+uv38bc8+G2b2TY7Nvg3F" +
            "wlnHf5fdGr8/Cmfb5knZWbZ5bDO7NkGgoom1afg6oazdhBqN8z+fOqHc699vs1+YAuxDwTkdppgtNcds6UlmgEwyXnFdNMk47d/N" +
            "GO2HtVzj6GRfzf/7eW/qHRrG02bhoR4OqrtDouxN0JHzqvJG1Rnq8BlqF1PUtg/O0U+q9d63PClNmElpnTAp68qvNgzZx/HHr02T" +
            "8JOMChQ92aQFRShf51lxvWinCU2peZbfPOtLGdod5p0hNe+MjvOOYpeEzAr3sHfKFKTbZqVZmP+0OhGdhonIB+IU9dg4YNmvd8/2" +
            "/tQ8NLQnztFDXRzWkIfE2Zu6r1ahMynPW5PPW6OYt8bo8LxVriC/5Ylq9TRRR6dMVIHKrI1MNrkxxo0TU05pih5t1JoipK9zb7ib" +
            "evZIZurdPP3x/HJ9n909318/fFQz7Wp9fjO7kvKcEO4fXn69/c4tBPjOzwX4f8pToixddvP758nedKjJftpUqD22mQYbr3LmxwGK" +
            "vL3ZUEJY1kKbeWCMzFw/n7qR8O5+v3u4zV7u8s3Mp9uH26drhlLNlPiYd170veuaDfTj50eji3aSUk6yE8QU2/4P35GnB/bIZiFI" +
            "+ELwHbp/uX76rjxTGhjNnux/fNqbMs3Eb+dOrvqapk7z45s5tIlOKQ4bmFKJMEVJ7trdELURp+jouyTv6FWg+swajycju6JkuI4p" +
            "VMz3o/K82ltoVc+qV3tMnzlldZtTQjazydffjb0Z1UT5SfOp6eHNbCrig3fpLpqnk1CS+mQa2pPB+OTJVOi73kz8YZfFS271Yq3H" +
            "k73/yRhRg5IRNcUxT52BglNMqGmQYoENVfy4YkSZTsPcLUblBHv/wPBlt5/+te/5PTzSp62qh/s4aPIfFmlvGhfnmMVUtsrzeJiv" +
            "tpvldlJdbyvglFv9f87d0twdnTZ361sAwThlw+efh81zVWoTIH62aRcgRrvnpXv1nkykZuPq7v62D41qFAt0F5/dQGZuDqQX6IZT" +
            "hQXjnQ3SYf0mYjH77fMf/703WRqYPmltbnj2oCZrBv46bczBq2k3Hu7mTfqFfYDfFTsHNnkG+dwZNE0d5QdaRndjTvlcKemuIYh3" +
            "12o4cpjeffqOcy1WU/ujkI1+f/iHYMpJnWpVHmo806qjEsyr0dicDCt70b0ZNS7PqJjf4O5BGZnFBOviH7NkJpj1bRycWg3HB+H1" +
            "8/Pd77ffcfoP6znRAGVfPo3+796kaxjE0yZfw8MHFd0R+Puzcv/wvjItbTYtrXxaWt874mmpXNF98/PQgZmHzmnzsK7s9kciM14e" +
            "HgXzTkrZVR5qUnYNyErbgdfDq6HE1Lq9fuY6l/WvZmbxjGTPeadfij6/TR+s1eCXX/E7pl8/f8cJqfhf96jKnp9unP2hL7F44siX" +
            "ntkMfIxRnGesi+PXwd/HJPa4DtmYW0c9rvzSaAHi4ZfH/C5vwVOe6uv+/mc+Fb8+3RcZQD/e/nLNqM9qw/f5+l/bQeKU8r9u3st/" +
            "efew/8uHa07u9f1eL/mM+spZ5Xf1kvIEwWmR+G2vRVpugVKv0mKKj/UxpeUWUxpUWrio3MJF1be4UaVFtK62WB/D4R1Fio+3iI+1" +
            "mPlHW9BjLebTcov5dFVtcbQP/6gsfoVTP6q1ODo/fliVW/ywqo5LcLSPID3a4vJYi/DoW8L35Rbh+6jSIgqO9bE6+pb46OjHy2Mt" +
            "0riutrny+Ofd/cebXZbJShcbVZw9P359yhU4m+08XvY/7y4ef/nlnp8U5MpHGCnrZWiOLvezpwiXoo0+3PT3qv3LaIqFc+snt/Pg" +
            "76dbtrjc3H7cKqcicHezXGz7qxoi28RKf6+r9M0BRx12STnv3vr6U/7ivaMv1gH3agPIPTBg5a7Alpc7wjGA3GMHVuwKammxA7+U" +
            "NEnZcI9hp3kVtrTc/MloXkrXpEp2awQ75iLo8vKHhGIPQHpg/VbHLS16vADR62NQucugpWVOKaEI5DuHnes13PKSJ2kIoeHYBgdW" +
            "8ipuWcmnKGL/QIw5rOR13NKSYwjLzYKVGuNuIlO6BpnlA1ipK7Cl5eaVlYtVAWKmO7DSi8HLc5DiWYBCkO0K8PiLoEvLT/wgr7ar" +
            "XHrQtU0AW1py6vPysOptOFhVV0UtK3Y1ca0epmsNtbTYAVprt0OtgpYXmqQQ2xQLdqyrqKXFJiFOQIwY2NGuwpaXm6IAZB0DlrsC" +
            "W17uOCQxiAE3hhW8ilta8vWUUJDFG/YLr8GWFZzn+tbvC6+ilpaa8NrKyqWGNVOroKWFpshNA5i9OOjnLQAuLXu5spGyAQcVu4JZ" +
            "VuZqYQR1oz2BFLsGW15uXrNKjdxFZpzd6dFgACt5Bbi05CAnCaYJKnS3I4RNPiMQcw12TyJELi1+iJnN54F85Tao9HXg0rIXJaIA" +
            "PnS7qOsKKX4Nu6z0M5RG+jkbq6ilpS6XTVKp2kHFrsBuI3acEBrqd1AshC4r/xz7cwzhWzdBh70OW17wvGKbdi71Om5pyRcExGQ3" +
            "RqBu5RpsabmZXspcSq70i4cRQm8jP0gw0ARc9m7BQKwHHOrndKzBlpV7gUJmC/Jc0SBfO+ioi7FLM0AivNbudKGGWlZsXvhVM5dM" +
            "BbK8xBQjEBvOdmDFruKWlpySyEVACzroNBchl5X+B3QFcaoCO+hV0NJCY16vCmK8YcWuwpaVm5cExxQk2G8CKrkAuLzslxDnCzas" +
            "2JedjhYCjGYQMoN6XaugpYXmqeEjmHgn4FkuQi4v/o+p7yl0RvUpvwi6PAFJXkowr6UOEsgO+803wZfmgYDcz7JGsF8/6XY9K0hB" +
            "Av6MEegxchW1vNShHxEIuSewYldhSwu+jt6DXMYDNdyrqGWlDpG74IkatfO9CoDLyz6PQCL/YNe2OmxpwXFAYI7VQOWuopYXm7op" +
            "yNUNWK+rALe86OqCB8pHijb0IXINegvZMciVFRt4uldhSwvOVsQEpSAHa6DHSyLg8sKD+OFgj1KroNt95nGElli/YJkG8NIcgNxh" +
            "MEGN9rDbDYYwTRBMJgnYazp13LKSR4heLRBIAKgNu6yJkEtLj0OiXURgFbS00Ny1FS+Qh7U7TBRDlyWAUJ6SAmRRBz1WrOOWlXyF" +
            "glC77VoVtLTQC4IjH8Q14YCOtwC4tOz+e6C0MaD2aw12C7l9EPVmOsBy+90+8ADBeGQsB1bwGu42kidgUd7QsncVPQ6Rdh7nOmxp" +
            "wYkfk8i/XOsXBCmELi0/RT4F0XNj0IMlAW5p0dMgRhpGPNdxy0pOkecDbVZh9y0C4PKyz9m2jyz1iw8TIZeX3o+088hVQbcRegoS" +
            "5g6bBE+AW170OEEzRH0IBT+CFV6AXF78DyCnDtYEVvQP3Q4dKPZmAbkCus4DO+dF0KXlJyTRb+dWRS0tdToFsWId2AGvoJaXOtYv" +
            "fIB2TLgQowCFKPJAvnBY/6sYujQBGMNc4gEVHXfL5BsvENUvN1gNtbTYPgW5pmfBXkCvwZaWe4kDnBCYZL6g6k2EXFr6kIAcoIM6" +
            "nWugpaWOQPYpsKMdddujQKUbAL6+0znVQJxGYFY6bDCcELm0+FcoXOl3C7kGW1buBMcgqdFgV/EaammxFwTkqhrsoVINtbTYQOlE" +
            "gH2NSdd0IomfIBDLxQaWuwJbWm42X5BHtAvsFuCWF/297+p3plCDLS03Bam/ADzetFsBhoT6Uw1T4dVhywqeXmq3iJUhywp8iSOQ" +
            "FLawztQaammxie9BxIKMwTP+VZHLS04T/F4/r0Mdt6zkVzDhAKBSX3ULBbhCiTL7tJbCdgAreNLNRGX7V3xFghnIkMOOuQC5tPQL" +
            "nwYrQiDW8Alo6I8QubT4fgSi3k3gSV+B3ULsBObQyISWu+vX7ifuAuQUAVbuCmpZsdd+NF8jkOwpwJUXRMilC0alUbTWT/QabHmX" +
            "OkbhKo1ACm7AajghdHnvE0h1uAmw7ylUcCcpTpB+Bwpi6PK3dBBFZKHfmYIAuHxmz5CZhBQmQT+sNSuELp23nLzPZshXlVnCS9l8" +
            "JFGWkCWOStkvYbO3i6SQr61FljAR/TZsaa0qbOkr2ETVgtc0/A7s8FcFkI97nBKYxKcGbODjtFvk45X/ASYyCrj0cx23rOQfSDj1" +
            "sX6S13HLnzZpmPK1ArrF4eIKAx0ujoFPF6vA5S/qrTJEIbTbeAx7S6+GW1b0JTOOESVEv6tqIuTyGeJYHxomiKuglp7vGLkEJPkl" +
            "rBknwC1fcIqGMFFxFmzFqSps+dRR730XJGzGMIDzw9WAyxvvyQImUgo2w0Ydt3REQeQGOItRqN9tLSF0+a07SaYoADmIGsPu1uvA" +
            "pWvxBPxKcwJySxE47a0Qeosj94DA3GoZAx8/14BLq7x1sqA+yMQHHnoR8hYX92IfZLGDPX4W4JZf60iUVwcAiZaETQsqgi7toeRZ" +
            "o2OcTQnSb0PXBF76bBLFSwy18AGnCRVjl54GaBXNyRVMFmzQG/oi5PK7HCiDF7Zqeh23/A2YKPJj/ZyWddxtquteEbrUr9qoCLl0" +
            "abbIwyvM/sVLoXhorV9hj0MSSM8FynpZ6LfpqcGWXvgo+uAH2rl36rDls+ZGP0B4Mkcj2IS5FdQt7rlOgYpRGsC3XKcdi1F6iC5D" +
            "lMCEXMLehBNDb5GywlN2o70cX+6AX6Sog5eOysEg1j1s9GEVtKzQOFxhCuPQgq0AIAAuX2J6tVrrZ9nWYMuHn9EYz/wYJvjOgA0/" +
            "E0CXlf89BTFnYWsTVkG30W5TivEHiAAUcwKt4+rQW9UmBbs8BVy0rqsTLy+kECKKtTNthMjl672EIYimH8DGJVRhy6fFpyjRr+xH" +
            "HbZ84YtpoGHoVQ229DmNv0p8D+sXVS8ALn8VmngwcVewpzR13PLqLQZJ5mHBli+ropYV+4c0msNUsgI9k6zDlnbKYQTijDQGsE65" +
            "KuwW83xBCUiCCwu4XF0duHyeaLTCGubHrsGWvyjhLoEuygFfABchlz53pWmMYHIHw67oIuBthh6kvBHsXr0OW1ZwNF3HIIeusOE2" +
            "NdjSK1uA3KXK2svluFrY5U2IvUWqjwR7V4jOtNuqi6G3OYb5McUgWaRNA/wYpga9TdgBVKDRYAwddtA5zIiuY5iv3zaBl7sacPnV" +
            "LgUpU2oOYRe7tFuR0oU/XwRQ9RGA46vE2OUzgCDqwZTGME0TNgFIHbl8hFm4wiDCA98mEQBvM/IzGGVvGmPokZ91VPZxGoY6VkWp" +
            "wZZO9JQuUYL080/XccuHEUd5WUAI2WELvImQS0/4lb/Ea/2Cq2qw5eMnSZxM/QTrdy1aCF0+jJJEMCfvsDuaOm75oDIfwyQ6Ai6b" +
            "UcMtv7oFsxQmssqGXd6quOWPnefz9RSBZLQzHOCjZwF0+R3NagWT6AXWsKnjls80j1ygm3IT2FTzVdzyuxjWA8wWFvaOgAC49Lmc" +
            "76E0SUMQq24ImxFABF3aW8+2AzylAuDleAM2EcghCaQ92IQugT4EWPd1Dbf8bj71MEyp9tEQdjNfA97mmjCaBWiun4UvhC4vP57p" +
            "57+som5zOZ6iKdse6be3EWOXtnXTcLX0YVY+0KtiAuDSNk9KYdwZwB98Hbe8P4NtEXAUJ9iPYNa6sQnr1GjC36K2lLvMCOVFqhCM" +
            "5T8GLjLVgF9eF17icAp0exBYE9aRy6dDgwlJhC3IU0Ut7+OZhoiyb0i/03ohdPmaDfzS6SxY67fvFUKXDlbxUUgiTz+HhwC4fOry" +
            "cJXC3JY2BgZs9vI6cvnLowGvqowjS8NblELs8l7eYE59kESIJrCPtwa8hccrAssJZgA7vKKutwlxsH7va5j+s45bOgNkiijU8TXw" +
            "HVIRdPkkiHECctNoAuvkrcGWFfzHFHlXPkhlLuDvXYRcvkLT0gdZ5UzYEk1l1NLfuj+D0O8T0OGugpZX7TP9MpzibtU13QX14yRE" +
            "Gl64EEKX3sSiKEGZG6AUhIERbJyGGLx8TpQAZhMLm9i4Bls6MQS+WmOgu3WgM18AXPrYNor8S0xjRNf6eXAbwEtzEMcoBjm+gD2x" +
            "FOCWD0WljEIUZIZ+370Ye8vUznA6ANiJ1Yxf2tYj0wDkKzBBrxzWYbdI8+rPcURAln4LOr+rALp0Egk/AtnNw942q6JuU3yQfT3u" +
            "EuSaJfCRXQN4ebM3TCnytbtYL8AtnSoHBThKgI6tYLOnCKHLh6iFOIqBsloPgaPUBNDb1nQwQXa8faz5ZejyVm9CSYRSEP+9YcAa" +
            "vgLo0oseAYrQHIGOfQ22fFq4yEP6RenVYEt79disYczBrfgT0OjkZvgtUlyHFKZSI3AVFxFy6Wkwn29ivvSLzhZjl2bAXYBkCByB" +
            "2jxV1O3KNeZGg6mf1m9CL68EabIA42A8gtWAIuzy0Uou1s/TWUUt7+eLkwBr6N2q4Zb2avGQVvYvkCXfgj3ZEmOXzyeG4xiDxOfB" +
            "JlYRAJc2dgO0xmyvgPU71hRCl7b1Cj9BoN/Zlgi5fKFi3yUUxtCzYMsU14BLj3xErgJMVohqGJnbAF766ycBolOgYx1Yg08IXf5E" +
            "h9e8RfrpPgHwFveyoCyeEfC9rI4WDw7waoFgruDCplYSIZc+1Vn4EcT21oa9iFmDLSs3oS7ST+wq6k4VOgcwrvxRbwU6B6ayItVA" +
            "XNi9FaruxsUuhwMMD7Buzgbw8onWKFC0tmPBZlqjHWO1XWY3skkEY/k6I+Cgpjp0+aC+RL8SMB3XfWYxzlEIEckAa+8JcMu7NGOX" +
            "6Be1XIMtPeRXEH4N2LidCmZpe8fFU0xhruCABuwIgLdJCg90y3oMXoq+6x1rXtwYKLsA7LmdCLm8NReD1F8HDlmowZavcYWBfBhD" +
            "2LQCNdzy9+rdJUpgKtmNYGsgCJDLn1qkPPUqSAEI2FvldeDSmg5fAn3roHu2Guw2Gv6S739BUucMoVV8Dbr05bP1iuA4AZEfeOyF" +
            "0OXzZ8KkTRrDXkHqmjLJ5fl2QQ6ngT2XAuDyiZNWmC4w1XDvJoQuPeVpiDw/ACpSDLrKC6HLR+CDXDQHLuhYRd2i4AnI+YxlAdc7" +
            "IR3vl3twQVgD6OvlXvdArPjKB6p0A1yWWwBc+kv3I6gUmbDfeg239DE8oSBeCxs29KwGW9o3GazDFUiaIOD9qwC4rOwB8tbTdK6d" +
            "b1aAW96cRSEOMIl0TKMigC4dfYFC/fyzFdDS3hpMZ2mI9UuBKAAuH2HnxzCTHfYGYR23fObHCKPVCsaec2BjC0XQpcv3IZjAWlh/" +
            "RRW1vHcSr2KM9NNxAuDScYXx0g9h9uqg33odt/yWNYoXMJkCoKPoBcjl6/al0cIPYC4Nj2APokTQW2h6mEKlwG75Ou4W9VwwDTCC" +
            "KksNbM8Kwctbd5ELdCAFbNxVcUtrPdfPo1IhdjKwpVrrwOVlXxASTEEyQpkGsPQC6PKZ3ef6XZJddKxeRVCgnzu+ilp+piOKXUqu" +
            "9FvdhdClLXr2fARzOxa2dpUAeIs44QBmaTeA835WcctKbkYecOZT2PPXZvzyjmpPvwAz0q0q9SZZpqltxl+z29r+IYSpUmYCL+9V" +
            "3K2TnKNoDnInHjj/TzP+NrfDQ5gSHvA3w0PUNf/VfA6j8w3g7FcV3PIZTwO2bsZLlGDtijo0YJelYAlVsgh2N7/sXK9omtII5jog" +
            "8AZHAFx63qcRjhOgLDCw0guht7gbrp/kFdDS+d7QHCj8AtSyrcGWt+5C9sXMsYap7IXQW6d1hrn5DRuB0gC+ZSaAgO2TMcwpLayl" +
            "04xf2ntPeW2ERL9VTwBc2s5NVqio7KyfZ08EvUV4OYHx7Qwt4Nhy0s2ns2T2kkdC/Y4sBcBb3J0Lp0B5L0Yj4MtzNeTSGb8QnZM1" +
            "TFAS7LGVCLn0F78iLgrWqxjrd8FAjF0+8wmIY29kweY8SZQUsoCx+GBNnQbwLfIdBWC1PKCTHQXdS3lgStc6Gvwi5G0LGxCQJDDA" +
            "dm4D+JYcBGwHqV85mwbwLTnA87l+WkCMXT7TNXKXCxJgDb2cIujyNQ5iBOP0gr1hV8ctn+UdxbF+MRw12NLRK2kYrvXz9NVgyxcx" +
            "4hWg9AtcqOOWj8b23WWsYyh2Fbes5O/XAVktgE5xYF06QujyV8hd/bb1FdDSKxoOCfURTPw1qCtLhLyNlvMJyI5+Aq7mKsBb1W25" +
            "WvggoQqmYYHXbalhl9b0BGl4cFFF3cqGn/JdsaZGfA27/Mk1TXyY2CzYXOYC4NLpItiXE6caxmkIgMv7blcJ8jW8VCsA3uLEGs+0" +
            "i8qqoW5Vju/HFC0hZjzsFk4MvU1O3wW6Wup3yUyEvEUqrBAznRlqmONVjF36u/epm8b6Wfd13NJxSmmQpBTrlxNKAFw+a0iMfQ/E" +
            "fzOEPaUVIZeO0ONFjnCcgMz7IfAdDCF2WQY+YBjZYT1YVdQtMtxGBERuCzq9bQW3fFzGghIPZis/hM1oLYQuH4kGktZ46MCKTjtm" +
            "dMY0hJHbGsDquCpu+RhsD0Zw24CNv/Y65rBeEZhsvkPLAY696pjK11uTaB2TWL9CoyLkLTLgxRjuaGYAnARPgF1ew7sLsMoFkwms" +
            "mhdAl8+dMZthmKhT2NDDGm7pZKeMOpQsQPy1sLeJhcjl04fwTLkw+TNg852KkMtK/2PKD7X94BLkuhWsA6sBu/w53ZprT/3ygwmA" +
            "t8mdg6Z6Js5B064ZETHMwbQDnQ8RJ90iErw0hqm0bMDGI1RxSx9WrHFelRbCYwmbALQOXD6leZhimmD9kqKJkMtHIgDVpYJ1VtZg" +
            "t8mS8mOKcaRfKIIQunz9QZjPHTaotopa/hw+8tbsXxpmvhRCbxF/Ei9CpjB1zAnYAL5N7XQYbQ97LlnH3eIGIaYrPwiQhhkkGsBL" +
            "e3MuiYs8ot2WToBb+ljan1Ko8vGgsguAt1nuZ8iHyRkAe49QCL1FlSr2+WwKAGnoym7GL582hMxwHBMNS3YJoUsbfihi/2TzBYkT" +
            "/aygJvTyaUI/LBBIUKINmyO0Als6CBf52drPPizY7oGCbH6GsFbQAQGknR40QNE8ixcwPNiwF4vF4KWPs0nK6YQQHzafWA13i3Ju" +
            "0RwkasUBDkyu4pa/ehTNU/3i02qwpVNFYq4+AqJh1jQhdGndjylFLklACt4AH+WLsbf75gOgFFLmEP67D7omkQpQSCgBisuGzSIl" +
            "gt5C98XrbBaQK6AsmgawChSil98DhFNC9LuJVcctb+8w8mC+f3sAbPHUkUt//SmKPAhrz4I92q3jlg9jS2Bumo9gbZ4qbHlvhx+5" +
            "GCR/ij2wYZ0ddeTSV9CCNGGWw3StX8ZIIXRprx9FfgJSoh3WzVHH3eJYO0Y+yLAPgc+1K7jlS1omaI308/DWcctK7lMS8aubINEM" +
            "oPNdhFy6aDPmB6MrP1qCJEgFHXsxdumjvffMREoC/fz6AuDy5V9gcoHDnulWUcsXPplOYRIiw8pdxy2t5dMPHwINgxjquKX3MMSb" +
            "oWQBs32HTaIihC4fwhMvtcsoUQUt77qdYQpyCQX2HoYAt/xJJYzDGlbwKmrpnQuiHsixnOGA6rc6bunrhoSEUOm+YePzRMilpUd0" +
            "CWXDD0B9VCLk0ifS3lzD8gZV1PJhiRSFOMhcmsKEpIyAU2Q1wJdPj5cyJoHuWwEnx6sjb5PoP53qt3mr45b2UqY0Qq6GKk8AvEWS" +
            "sBgnIPHINmwqCRFy6eKNsU/9WL9USXXc0r66GEZuA1TVV1FLe6iidAojtwPqn6zjlt7AIf1Sh9BO3mimHBYgcXWgLooqavn0OMkC" +
            "JLQaOKqujls+QQ5egSzhwDmwyqjlPbDxAiSeANj/Gnea5XlKFZcSl3h+oGGCz2b80kzM16siMTRIygDgy+MN4NtU5osTlMAktx4b" +
            "0AX66tilGQgw4YUBkH6eSiF06W0MjiLs6hdTWcctveD7qxVIJOEYNvFlFbZ8NdYPOIDR/QPgYqw14NJK//0qIBQmLxJsYnMBcOl0" +
            "IWQJcl/GAbXrq6ilFRz1QWoPDm1QR0UNtvSdCaDdjA2q3bruZRbYDz2YfEDAnikRcmmvnAdSqWMIGzBaRS3/heP1D0i/a2F13PKz" +
            "PdAvlqQCWjoXBAqWa6ph6JQAuHREhe8tCMhqZhugU10AXN4Py/Z6JF5S/Ux2IXRp09VfJot15FP9bgQIobfYqFIY4WE9VnXcspL/" +
            "QGiYRnPkUf2uAYmxS8/9YLlII5B0vgNQ8QXApXU+oR4vQw13HcoYgBq2BwSQ1gEwlr1twgYbdLTq3QWOkyhN9CuhLkIuv+6zeQNT" +
            "dBQ4vkaEXD7CJolRFBCY2Kox7EVAIfYWsWV4TgJPvxoGIuTyp9L0EsPEFo4d2GPpGnDpiFofx/leEeRiGLDh0wC+RTL3QMOzuRps" +
            "+dIdLgFa8sbAtTtqwOXTescgJxTAV0FrsKX3OexbWSPqgYgOutKLkMvfjvohYQrTd/VLaS6E3qIw2xQFPtBaB1x/UgBd2s71p1MQ" +
            "Kw84mriOW/rGVIj5szD5fWEPJ4XQpePvQvQBZuSBq1DWcMuXqZr7QDsb2PIVNdzSdt0yDYK1fmNexy0tOYq8mBd1BDnFAN3QCaFL" +
            "3x9wfTfQ8MpMHXebG5KsG6xfmSIRcmn7jn04OE8HrmHYbQP4Nrnss3lApjpuaYXY5SsZkMCP9DvCq+NuVccgQEuQoR+Bly2qQZeP" +
            "UiEfcJQF/nyR6FeXsgm9fIk+102nMImuYK8X1YHLl+P1YQqWWSZsKV6/W8GyFVs1XKAyzMCJuwXIW+k9DJb3B9ab2QBelgObF/SN" +
            "/EtMYwRTyGYI6tpsxi9fmBbjKI60XAbF2OW1wXy+1i96rwZb/qrVJYwGhL1jVEHd4vxytdYv2VsNtrRnyw+xfoeWVdTypTnnJPKR" +
            "hslr68Cl13moguvAUSrdi627ZLUCkdwCPqmtwpYvSZVSkHoUFmxgTh23/FWyS7wiCZDzHjbZmxi7fJIMdIWxp6Efqw68TcIroHqU" +
            "BnTCq27mu0viJAVa2W1YZVcDLh+WcokjD2aJGwxhI1PqyKV1fUp/TIkfY/3y0wuhywei+TP/AwZZ7oDvlAqht5IfrRaUeDA1uIe2" +
            "A06CEH8rJvgpaKxfYiwx9hZB2Sn1gWK1gM19MXZpV3bg44imEcgcgI3KFkNv8xEEOpbkruGWj9kJQax+2HD0GmpZsX9MMUxWb9j6" +
            "YzXY0g5rHPqRnyGQgBXYmgUC5C2ln2or/bSbyzpygSLRTVindRW3dCg6THwasGfjh46hafzC0hRqaz+xoO9aTbvu7n/AQbCe+SB5" +
            "IYGPp4TQ5UvM+pGGaexrsOUzotEIJgmkBZsPrQpb3p11NSVr/bL213FLR+FGHl5xpxBbKbJLU7+CwgcEkI7LxXgVr2Dy+AOrPSF0" +
            "6fsnhHhXfuIu9LuIIIQuH5d9FWl4wbaCWnoHn2AcTFOQhBKGAyq6EHqLOlVTjGAS6pjAhaqqwKV9GGnorwKgG2ewgbhC6PIHeJRE" +
            "hBlO0TwFceLCnmU1oG/JAqaMznkWL0D8O0PT6oGLBhlaMhLhDwuk3xFHE3p5qzggcQxy0gVcw0+EvJXrg+lY6oPkjzVhzeIm9NJb" +
            "4QAlWL9dQQ22/MEOwVmg3w29Om5pJ0CA4lhH0QXAW9QxDPnVPg2lF0KXP9MiIB5+2Dg2TLrFqzLzKUDUT9b6qfkG8PLz3k2A1nng" +
            "SV/FLa3n50DrG+wxbg22tN/vksAcb8Bev63Blr6HscYRSFz+ENS/V4MtLTeh0dSHcfLA+rhFyFvkVCIwCaVgcwrVcbe4bR0n2SxA" +
            "qoJ1vTTK6wQnZImjkj0Pu9I1CNLq3mFG/VkCSoczGcBfQayJ0Y6MOFF2J7mBDXPQBxs1OeTvqvFL/VfMpAJlYwi89xWLIZ2GjaxR" +
            "oN9BUA12S9cfUC3QIWyKggbwLTmAqvBsGT1w0LXQ86YbqBrAvXjDu5YCnvokAjGbJrCXWGuw21lN+tWCrMKWPgtd01C/o8Aqavlc" +
            "VHRO9EtEV4Mtb+9MKUw8M+wttips+TsLhK58ol8sswC4rOwfiOcjN/P8S5j8eyNY27YRvnQ1GTxNA6Sfw7eOu0UmfTrTz7CvwZbf" +
            "0LhLCI/nxIDdz1RQS9/XZXvjbMrzdkIcacHWQBVBl7fjmaaIMVs12E48BCoiMQLe1R0QoRMfM/wGGKkLIa0aMC+4S2GKKwEvCGLs" +
            "0p5AEnhr/eZBDbZ8Emqcq1j9ktCJkLdM1RQRmGwOzqSHfE1V8C1zuMCk47ZgKwiLsUsfgV+iAEWsL/3ScQuhyycmTedzmFXQgE3i" +
            "UAcuH+IZ4gTHP6YwRgCso1eIXb7cEIW55wi7L6jBbmEHQmWkBHZt+x1TUuanhSCSD2zwU851N6cH4anLPwDVFjNGsJ4PIXj56z4J" +
            "poEPkrPEgr3bLYTeZq8DmIYbdr1vAN/SCRqjuZ8kiPogoY/A8b6HZWjJiItW1HcJjUByefbBh1AC6XNPMtcvw00FtPQuIHJ9HCVb" +
            "1/rMpyDHA7CJP44I0ZaTvB+MKFAowKAPSsQydGIkX4/0O0M6LEO3ORJhCpLUf2j1OElqQnTihBeKI1cgnAx746QuhPSaQqEKHg1h" +
            "lxXatdQR26rCZAgcjoB32N0sbYVB1+UDR1CxO0dYUx8m/T9wNE0NtrQbMUjjhX4HzHXYbXaUC5g9A3DCLBHyljunlR+7MEXNjD4C" +
            "aurwpbU8ATpFgk0DXIMtX8zORRHWLzdkHbd87QugGwKwxwZB1xsCc2YVwhwXwUZQ1XHL5wcM0Pu1fon/67hbann0YwrnLuxDz4sE" +
            "kN/d7SoAOiB2HmyCjAb08mky/CQB8qHDJkSuA5e2+EACpSzYWwK0W4SUhxlnSUqBVD9sqrgG8NIXJVDA1hA/wgNLv1KGDeDlvRmR" +
            "h0Aix4GvhQqAy9d5oxFQVughcKG3GnDpeIn1lH1DHormWMN0YE3o5WtfxayDBQpDmKUPNqC8Cb0sC0t/CiM+7M6nBrtlgUtCsX7q" +
            "X4y9VbLcDIdTIBfnGDxdbh1829OdECd8Iw2UPran050GIbpxAnjkNeiPlO5nXuX+rvzI0/f8XCxDxyiLzezTPMyiJoX0usJ6CZF+" +
            "WffruKUTU/lxQqjvgswCG9amFGOXjkklPshSCpt6u4pa3ntE8gQ9M/Zfvhr70VK/47MjQnTkhFcyAlEJfXJSFULa24CBLAlgj3sd" +
            "d4tUvCjEgX4X8wTAW+YeCsjSBzGY+shBVQXfkoMZ9ecQwbjDQR9JqGroW7JAPB+kJoPVRxaqKnj5sjwJ0k8NVFFLS+3PfW5W0xRk" +
            "6IEdrk3oW9xYyqYEJL7CsIATtdSRS99Op76HYxeDOFhsA9QQEmOX9zi6S0xhzADYuFkRcnnppygAiRkeA9/MreKWjp1FoR/4MFW5" +
            "gONnBcilvcxXGMPUHwVd72uw5YuuzJGG2WhqsFvsdRICUkzeHgAXmK4Bly4wxFNWohVxUbBexTBJOGCr7jYLIB9JfQVzNRv4A6jj" +
            "lv/yVzD5CKETkNRwS3t40hjK/WvC3o+pA29RlIKCFFezTQO4JAXtVlYtJCB3SYHzDVVRy+u3OcxMNyaw6m3ebZ7HK3+JswT5EMLD" +
            "bmPF0Nseexa3bQOgm5BDy+nj1LNBiG6cwN0c7ud4vEmKjqxA3bkHLsJ4WIhunIClbh7CJq8+JoV8EHrswiQvhV1EBbhlRV/jICBX" +
            "mUsJTMF6WJu5Cb18ZmOyAqlOYY3HsGmNq7hb3EVYga2iwBX8xNhb+IVJlCbZNEAwhTqgUxc2wJf2kxKapDAb5zGor1AAXD6jBglx" +
            "4CP9oiNEyKWNgjRJwyib0dTXUAs0oZe/lYEiqI0V8BGpELr0zhIjnsFhrt/FexFy+X01SRLsaSh8Hbj8CZlP15mXxol+LnMxdulv" +
            "P8AUpqgrcKX2Gm75HKY0gElaDxwyLAAuf/+S6039XKdV2C2yaEGdkECn0eq40SeUX1uEK9BhwF6WaIQvPQMYjxTEf27BxkQLgMtH" +
            "QpGI75Y8mEIVsJU6hNhbRoKuSIx9DyRWYGiOe4gGFQnQkgv2OP+yIA4SRj0wUYffNjo49ilMpd5eZkQdfkse0iDxQ5SAzAhYFXFA" +
            "APmT5TRiu8ooCwj1dMzH1gBfOq4opasAZ4iGBCaKEPR+WRN6+RN3PNPPPVpFLW0xkg9Yv6jZKmr5UwGULLJlBHQuAJyPsAm9fE2z" +
            "yI+BEnPB3hgRIZePpqRuChVKB3ssJoQufSaYuiDeAeBbozXY0t5AnqQ8RHOY7RGsM1AEXf7uMHJ9mI/eAb4vXAMufQ6WFwGcUQLj" +
            "Ch7DppcXg5f+7hc+iKFjjWErHFdhS6/5NPU9EG8o6KjXYMvnYSLukt+z184dKELe4n4QgjJxHOAbQqrqrRQhJHDBcGYv6aeapOjG" +
            "CljYJOx98SNCdOMEKtXS0Hb646RzpqVyd3B5yhyjP1IU5CkLVwt/6gPtHGDjr0XQ5aPIIg8mix9wBWQBcOm1lMxAvCWwtWCrqKXP" +
            "0yLPnxP9wgbruOXPClAQYKAsvsBxM2Ls8oHzQNIDlzCgnbMXT/nhwjpbsH8D5W81YSt8NsCX3zViFGYuSlygKsCwaRcb4Uvr/jTi" +
            "kXgaZlqoA5eVfciM671aGPoFFh0QQHo1dNnmi+lVmFRLwDF1DeBbRFm5MKUtwMOr3G63qeIILXEWL30NK9iJscuPvbuAcSOOR7Bj" +
            "X8UtH0OM1mxdjWOQi9mwMSMi6NLnJgvueAciwBjAMiAGL1/Obc2rQgBxYMMGDjWAb7MAAhFgOuCrX1fpQxzwCE0gLQDrURdjlw8u" +
            "Z4o0ApsDIwe4spEYvSwLP+AgAFsNHFgOxNilj1FxHCAoBsawCRfF2OXTMSXcoQhEAXAYaQP4FqXq3SWYUQC8IIjBSxsFJMAhGAVD" +
            "YLtICF46lGxBcOS/ByMBeFFogi+do4wpVjAOxsAVOkTY5UOI0QrOPjbGsNOgAb30jcuFn2DvCtEZGBET4KuXzRJIb5rpOubn0GBM" +
            "TGCr9jTAl4+7w7yeKtS+CfhWWgP6FjvHKaZzMBZM2KjzJvjy8WiI5vfZoXiwTNjz5Cb88sUa6DLE7gKMCBtWOTTil44pYU96+NIP" +
            "AB0rsJEljQLI+1fY1EJwPMAeOzegl14tUDglBI4E2DSPDeilt1UpijwfjgTYXKgN6GVJyL8plxKXeD6g/QDscDoihbS6XOEVHBWw" +
            "PlghdulZ4S+TxTryKRwLE9gJ0SiAdNEf31uQ+RyQCFATogm+HA0J27kmRWHiQTfZSeDtX2dqLfov10+fM/bcw8sB8SuwW8tsKJV5" +
            "0JvQRhehTYVCj3oU2uwitKV2pPuT2uoita1QanvQo9R2F6kdxWPdn9hOF7GHCsUeDvoUe9hF7JFCsc1Br3KPusg9Vij3uF+5x13k" +
            "nqj8uof9Cj7pZKyotNC4X6dPyY1udppKQ83qedANeWstz1awQFM/QYnK6d5B6ueXp683L1+fbg8IXYHdXuYsXc0pT2Xn8ti7gWIN" +
            "3xsHdTFUUWIoVv5nosRQSInKbY1xRk5MhZxYiu3/c3FiKeRE5Z7IMM9Iiq2QlG5bJnxJMjelFEfuei8W8WzMOAqZGQIw08Vr0o2Z" +
            "oUJmRgDMGOf7nOQ3Y1d+5AFYadDfTQV2e5nhrDR70CMHXa205r4Mtbb72TgxFHKi0kwzzzhPTIWcWN+M564bJ5ZCTpSaafYZSbEV" +
            "kqKjmXZYGlXM6GimHZZGFTNammmHxZGjpkjxBeJNgyWhCryD2HCmGrxdckQQZawYWjmQjgiijBWV9ppln5EVUyUrlurDt3OxYqlk" +
            "xVb9BZ2NFlslLTpabUfEUcaNjnbbEXGUcaOl5XZEHkmrNs/jC2O6ARuwFeQd5IZ1s/VIQ2dHW3Nnhl4elMOCKGPFVP3JnI0WUyUt" +
            "Ko030zwnLZZKWlRab9ZZZ4utkhYtfW6HxVHGjZZet8PiKONGT7/bYXnkyMmj3wCsN3izpYq8g9xw1tu4Xxq6Wm8HOjP0Csk5Ioky" +
            "WsxvJ7K9Iy2mSlos1SfIZ6PFUkmL0rs+Z9UttkpadDTfjoijjBsdzbcj4ijjRkvz7Yg8cuQUZYAAnG8OuHKpQu8gOOBVhJ556GrA" +
            "HejM0Mt1cEQSZbSoNODss84WUyUtKg04xz4nLZZKWlQacCPznLTYKmnR0YA7Io4ybnQ04I6Io4wbLQ24I/JIHi1HmM7XABac2UNs" +
            "RhV7F9HhbLgejJVjoqgjxtDLXDkmijpiFGfMOScxplJiVFpyk/N+SpZSYtRfMj0fM7ZSZrQMhjsijzp2tAyHOyKPOnb0DIg7IpAc" +
            "PZfE96COVGF5qCBvLzacNTfsl4WutlxzX4Ze6/JhQVSRYir3YZ+LFVMhK5bymP1zsWIpZMVWfsZ8LlZshazoaLsdlkYVMzrabYel" +
            "UcWMljbbYXEkXZTrOPFdAJutB2ulhr2L6ErttkoF2B5Z6Gq15Qm7lcyGUuFHWAoqoNtLDDcJhsPeGOg6Bd6HKNZTIVSQtxdbW2Vw" +
            "WAjJ3FqIhjolJNjglRdS5/QDYvxdOTD0iu0VC9CVBPMbSmjcjgX5nfiUYuz50TzzcKRR0rgK7PYyq1QF59lRHpZGFTMGADPm+agx" +
            "FFJjwmy2z0WNqZAaC2K37QzOxo2lkBsb6Is6Fzfynj2PojmJMuSyPsK14sUXlIUa8i6Cw4Z098hD19XnUG+GVhc2j0mijhdTr1PX" +
            "Y6KoI8ZSnmzifMxYSpmxle/1zseMrZQZR/nHdD5mWtzMIzRBgUabwB3gNnKCefwcpwehO99+F/RiKPR6GkbvJBhKSDD1OQJogt+d" +
            "BEth3dnRqHcSLCUk2OpIsMbj3kmwlZDgqNSL/StG+UUwSmmM6VqjVfAVcStJwdbBsdWH2F0XQmE3CldC0zT7p8FQQ4Opz8ffiF8B" +
            "DZZSu8jon4cWNZvRJaaRVueiO8htJNX5QLhJgu48GNrzYCjhwdSehxa16nG4CnDG65OptYWAhS/Bbi0ynD6Av255UAxFjCjVDMb5" +
            "KDHUUWLqVWzgoByKKLE0u+FyUJBWnPC6QXotHiXcrWWG058jp0cKFOnPeldK9ad1PkoMdZQoDb4zz0eJqY4StYnhzcHZOGmtP/Pq" +
            "HaqPK/vgYAu8vdRwKnTSKwmKdKigL6VKtLd1pUEQVaSYemUjPiyIKlKUKtKheUZW2luiPJO+6kxTvawmG+DtpQZ07vVnZ4gFUUWK" +
            "0oSp5uB8pBgKSdEstO6wIKpIUalKbWt0RlZaq9I8q7VWBb4qwNtLDahKnV5ZUKRKBX0ZWmqNBkFUkaJSlTrmGUkxFZKiNO/08Jzf" +
            "T2tVmueX1avaTgV5e7G1zgJ7WBBVpGiWN+ywIKpIMTXL5XlYElWsKD1rMofnpKW9tzRP7ainA2gLvYPggIf2ve3zmyRRRouh55ls" +
            "kyjKeDE1yzt4RBRlvCh1nQ768w01ydKKGJ5/Ta9ydmXgrYUGjovsjwRFGrXelaFZzpiDgijixFTuTT4TJ6Y6TlTqUcuZnJGU1lo0" +
            "wHMceUjp5Zr+VOk++m7ivwmlekAalexoql4PSKOSHU0V7QFpVLKjq8o9IE6rfLcuugQMaDf7yvorFkOOkXjhr64odpeAOhh+RTog" +
            "hRwdV37iLrJFClmRDP5084AUkhkhCU0ymvpRDPi59OAbOCRHq2Qp8TINgmyOEgwcldhLupRD0simmQ9cFJEsIVeQYUbOoI+KDQdF" +
            "kZw22CWZh2PM5uGURDhWeQEAfJYIwLcXnxKmpg2drtAJ0bcgIL5C4SpLKMbZwNDK4BDCb81AzuHAVmqM9kfAK/qOU8DS6h6UEH57" +
            "LZD3ofIjGPepBXboWxBwmfJ1hZnvccJ0aYb0UwQCCbrwsPJZJ5xR/b4HoQyduCCe0hlhOD3zsMHfgoMf0mjOg6lQEGau4pBBeAaq" +
            "6FsQEGLPT0PVX8KkF/HL2FsIP/XnmuqAPeTtZz25CrRbC0vQO37wntYfvNeJgFnAd5ixfjO/hr8rBxnFnkZ55hoF6MzDGgfsD4ot" +
            "w7652AnRmY6rhZ9g7TwGYhnakxEnKEkVuw6MXifGvgTdeTD1s5MFErTgYUUiL3dD6FUBoAq9reTc2EpoGi21SqIixt+Cg4FRuB/c" +
            "BaZdI0fKdfng5a9hbyO/mfH7Np2zMe7LPuxB9H3YbcS2simKfYVCmz0I/Qq6jcjDLHZTOlV7EagHqV9xt5F6xNQECRR+2E4fMu9Q" +
            "txF5nLkBuspW1Fd6j7ifnWAVfRsCJtmMpFGC/CgrgjuUXgIcOf2s7g1itCDEGDDFkSSFrcRDfzyt9J4Qfhsa2Hrp814CpHoD1AMJ" +
            "FfBt5Dc3XTAS88MG7bbEIgnaEGEV3YSITgOseOPTAwtV+G0osAvbEa1WgXI3cR8cVPC3ocApaKTIj5V6yqx+GKjCb0PB8HWJufLj" +
            "hR/NFRZo6IEDIf42RIyyeEHTaYYvMZ2ziRXppxVEIrShYrxdbRPqT9OuK2XJVuiDBgH8NixMMj6IOMo8ilEYa7aBEMBvQYI5KFTM" +
            "nKJIrc+4FxLq8NtwsLG70miFLpUuE2YvaqGOvw0JZlYE7OQRropDzfogoYq/DQdWtiRkuc5cRFX6E3qQvoK8jfDc3CIrn98aoWzF" +
            "9bQLNxRJ0IYI57Wb+McUUf2iS4QitKFiuDE4EhSoLevZAwcV7G3EH/FM1HPsZZe+mxClhwe9UCDA34aGcbbiUfzqbYSe1sca/jYk" +
            "TLL4inR0q3kpGw0SZQlZ5rZ7n5/DK/4W0luDzccUYDRba+dUqsFvQ8HGynIDtFbsTemBgDL4NuLbGwqL8IzOboRa/tIeSBCJ0IYK" +
            "Z9PPFcYrtUT0oxAFArShYVjcgAv8QMWmoeRFcHogQQC/DQujbM6mE2Mxi5M0XGlmIgjgtyFhnCVpvMxcEpA0jFRnXOiBhpoAbVjY" +
            "O80LkLeepnO9boUfkKIFHfZgsxmPmZ4JAv2Cj+oCtGHByNwFClc+78Zd4DhRqCF6OJkV4m/Dg5mtULLIyCzjl8vTCGumKYUCtCHC" +
            "Yntz9nFhGmchidIQR4luVIhFaEOGvXXlT5muwcpvvPfARU2CNjQ4GcUhDlkXkYszmqq98N5TsG6DFG34GG7PNhYocReBWiO7j2QI" +
            "B8Rowwez0lAwJyFhX5yCL6V/jSESoA0R4wxHbD2KEuzlE0w3HgT429Aw4eVI3MUsDYpcJHod4Irgt2DBGeyR6aH5XGl5KqOny+Fi" +
            "KdrQYWR4NvPVpu/uZ+XYh95GcjMjeUQEuYpU7MLPEu4kFKINGVZGPJwlJJvR1FdoWvbgk6ljb0OAnV2tr3gBe+71VzkT+nFT1vC3" +
            "4cBhqmS1wlT9eX5fKqEuQRsehtmKojXrRXU0rNELCTX4bTgYZQHPQuNSEsfKk6H2QEIFfxsKxqUwIW6BKr0M2Ivt2CREGz4m5a5U" +
            "3xfuh48GISQTwPohZtuzqZ8g5RX5gHO9lpG3F1tp2sHyDcn+GOieuXPj8yazbE1S9TXDoRN21uG3UAxDc9/b61M30G2HLZagDRXW" +
            "zrfJSZ0H+sX/NIjQhgx768mKFz4OPN2IqMNvQ4KTnwNxKkM0912IUKBRD7ssgRxt2Bhu0tnxbvz5ItE1MkokiBwfAX8KwIjo4Qyj" +
            "Cr2D4HDZi3u4jntEEmW0GJrV6jgiijJelOamGZ2VF1MlL5ZyM/RsvFgqeVGZDLmPWp1HRFHGi9OJF3xJMjelFEfuur/L70fEUcbN" +
            "EICbkXM2boYquRkBcGOc8aMatSjsgjxyBWHFOT2Uc6lg7yI6nB3XQ+GSY6KoI0apJWedlxlDKTNKbbnJeZkxlTKj1Jozz8uMpZQZ" +
            "W7MCScdkUceMjhbdMXnUsaOjTXdMHnXsaGnVHROoXYHHzh7K3l1zFeTtxQasVGj2S4OqSrH1vgzFyaHOx4qhkBVTdcLks7FiKmRF" +
            "pRVnW845aWldibtQ0loq1B30DoK/CZXaJIoyXjRVqk2iKONFU7XaJIoyXnRVrE2ytDhVDzCapzjzPaUJrXs4RS8Dl5Ocjxy/eh1g" +
            "nqVGeYgq8CSooW8x7ElKkwBFXoYid0Go2pol434itoUyqODC1O/quFCGLlxMCUpWPnZVl7PpKalAkxyKKLH0CtY8KIciSmylF1+c" +
            "s1Fiq6PE0a9ybJMYXRgpgt3UF9Tuk449GRRQYao+lumfCVMNE5bqKxD9M2GpYcJWHQHQPxO2GiZUqs3h6CxMKFKZQ5VMnEdPDNsx" +
            "8QFHbAnyFr7qmsOW1U8phZoALUngpfiyOaKe0vIB5sTpjYWyBC1pKJ7Py3NM/bnys/t+mKgJ0Z2MOFSbKNkwzkLHVozuhIS+pzRO" +
            "angOOgohWpIRIsXld8z+psQWe0vRVd+5n/D/9SN5h/v2/PGiXqdydWCOexv6igTdeFCtBQZ909BJA+RzKVY/GfrThRUJ2hqQabzI" +
            "VFdeMif92Y/7+LtwoLxa/cjpl4QuleqHo8xFaeBR3RJGl4G3kXycrdJwtfQj1Unb+rlEXYffhoRJFvvzqHtqpr6T1pWBt5B8NNjx" +
            "57IduW7JBATw25BgZAkJp5sL11cBxKVxow9tIBCkDR08WwX14yREbHmNyFWIIr0+iwYJ2nBh7fU0R4lumUdE+NvQYO91s6I4ZptQ" +
            "3WoTNsnQhg5nrysFerO8k7D72VEKhWhDxnCvn8BPijIeIDq0l2nSJE4bakb7Uw4jGiggp+p+6MXKPiBJG17Ge71N02AKOGf6SF7T" +
            "LE8bciZ7nXU/2eh7RyKC34KF8a7OhYt4HnsURV0zKfe+4jTJ0IYOo9QVns9140IkQBsiuGmXRetshS79wCeaWaYi+G1YsDbdBDxF" +
            "N40U6wmjBz3RJEIbNuwMUVed+HYP0m8htxHXYWtMFK31qtmzh7qNzEO1Om/cg8DD9lrOj/P4CN9l23i2nUdugFWGxtk9ZUluEEMN" +
            "IUovrPTkrG4QQw0hSm+qjM82QyxlhNgalm5qEEMNIY6GR/4NYqghZKi6oNV5CBkqI2SkYZxQgxhqCBkr/WTOtsqMlREyUX1P9Cx8" +
            "TNTZZQPVhtl57LKBOkYM1ZbZeRhRZ6oaSm3VydnmiDpb1dDwUkeTGC0Y4VmM+K3kzjee+vZflYF3ktzUVXKzq+SWrpJ3mO2qHfh9" +
            "Cd7SaY8veX2LbaKybI5ZJyghNMMoTjA1B8ZIGy5Ok6X9upCQ9VvwclXFUEOIUstheDZCTGWEWMrz1JyFEEsZIRp7uapiqCHE0dcP" +
            "WhVDDSFDfX0YVTHUEDLS1+1XFUMNIWMNb8I0iKGGkIlSQs72yUzUGWZK8wna57PMBuooMfR1ltfkUESJqe8JU00ORZRYSqtrnU2V" +
            "GOosVkO5yXoeRtSZrIajrTu0JoYkI/6lH0EUO+6jEF0NfIvZsOlDpSO4l4DOfdwdxDY1FdvsJralqdhWN7FtTcW2u4ntaCq2o87v" +
            "vemS31Rf6u/5rkjTYmpckcjDdLOGDnR0e9cl6EyDjs7uugSdadDRxV2XoDMNOjq26xJ0pkFHd3Zdgs406OjErkvQmQYdXdd1CTrT" +
            "oKPDui5BZxp0dFPXJehKg5a+6boEnWnQ0R9dl6AzDTr6oOsSdKZBR79zXYLONGjoa64L0JkFDf3LdQEUuSIWiCeKwzh6G1F4VXEU" +
            "sbRL4vA2WKqKo9at5S7Yv2P8Zhxbr/K0Os1JfHeJE/1pOlmcFvo5ZCPAupphlCx0C4yuYW8vf+xSojLrZI/i76C3PxnYzCBtT/9K" +
            "+BXQYGpOg6mGBktzGiw1NNia02CrocHRnIYW7t88U1R2idIg0a3yZgW76mtD4zd0bWis3A7H8/Uq8VGUrRYoxhpdrmwhmFLLXFvi" +
            "5OUCnXHmW51xJvCMM9/ojGt7WZj3ks0CoqDucu8GQA18VwJMnQnoNANQlE79WEvxd9BbC0+RloLnsFsLHbuIoqmWgu+gtxaeVxTW" +
            "UvQN8NaCkykO/Hip8+jXROhMBl5jrZko8Ku1NyNCPd99c/ubmlhKbU1NSZOVCnCmmW9zppmgM818kzOtpT276UPTLU0dfWcKTK0p" +
            "6DYL8qKN2QIjT08SSvi70qCgIu15eehQl3bTj0vXcYICPUl4Bd+egKk/z2jKVK3Gk6EmQ3s68Gzmz9d60rDD3l78zRmSvvqxLEAL" +
            "It5vK/fNA7ab0oyEGvjWBATY01L2AndbsQMUrvSKCNqHrSz+0o9QZg6MyVsIvtyTRc1+y11QEpFYswvFp0qjLoZXQ5JOFqeFfil1" +
            "kaEgQboVlRNL0JkKN0BXWjOxEaAzEcxmoYnWTGwl6E4FSek8QHGsNx17UnSmJPEDnBla87ETQQ0Zpv5kmMrIsPQnw1JGhq0/Gbbq" +
            "CM43YtCXhVFr0eebhTdj0W+lUWzR60XSyeJ0UDzFHjO+ItTTVO+UJehMxYzfCqVac7EToTMZP+ArHGjNxVaCzlSoLZp9Bibal82u" +
            "9LMpPG3ozcaeFMooMd8EJaYKSrTe8VVEUEOGqT8Zre9p4hgHqzRaZr6RsX/ed5sYXhrNMYmyhCxxtG+N9XJLTySLAlKs9xYEKfY5" +
            "SClk6UyKmZnvTQhSrP5J2crSkRTrDX0+lqrPh3f0VmbKqywKdMrb+XwMdZ/PW1G0lipFa76hmWKqmynWG9IplhpS2CL2Zj6fV1k6" +
            "zxTzDekUhaQAfT6mcwZS2nw+M5r6SZZQjLMpiWM1xVrK7mdYJpoFUEJElq7mFHk4c0mcZAOF22PLOgcvdXkAaFLpUhkOz0+TAUOT" +
            "qf1XVpcHgCaVJdVHo/PTZMHQpPBI3voWdJMNQ5PCjFvWeHx+mhwYmobqaLJt+/w0DWFoUpg91/kWVPgIhiaFmc0cxzk/TWMYmhRG" +
            "Dw2/BbtpAmReKjTDx9+CDm9TIuJIbFKereLNRFptpVEcaaUXSSeL0+EoeJPxJo2itaYnwWUJOlPhLlDgu1hrMl5l6E4HiXwXBXrT" +
            "sZOhMx0rPwi0vWVUEaE7GTw2R28uNhJ0puLKj+bY05qLnQidydA6yqoighoyTP3JMJWRYelPhqWMDFt/Mmy19+R5mvkIJT6JUPA2" +
            "bstXJFJd+eoNVb2SZgdFrs87VXKKWamSB19eoI5e0dzYdjzz6RuoY1WRRhFHeZqPt3GDb1+UFsvSPr/a2W018F0JMHUmwFRAgKUz" +
            "AZYCAmydCbAVEODoTICjgIChzgQMFRAw0pmAkQICxjoTMFZ3uhSts9CP/OL3+h8vVcXpME1CnKBAW3PpFX1nCkytKTBVUGBpTYGl" +
            "ggJbawpsFRQ4WlPgqKBgqDUFQxUUjLSmYKSCgrHWFIzV++Hyjt+OI24rjupsWubgDWXTMgddDom2ybf1PEbdR9+ZAlNrCkwVFFha" +
            "U2CpoMDWmgJbBQWO1hQ4KigYak3BUAUFI60pGKmgYKw1BWPFsd+bft9I7PerNB22IVeI22C6+uZe0XemwNSaAlMFBZbWFFgqKLC1" +
            "psBWQYGjNQWOCgqGWlMwVEHBSGsKRiooGGtNAYBvLu/47fjmtuLITxSah6huKyBmxr+MrhZUPaASfL40CKGEDfMtsGGqYsN6C2xY" +
            "qtiw3wIbtio2nLfAhqOKjeFbYGOogg3zX6bSNcV0zsDGVgglbJhvgQ1TFRvWW2DDUsWG/RbYsFWx4bwFNhxVbAzfAhtK1hTrX5bS" +
            "NcU5xwq7FUIJG+ZbYMNUxYb1FtiwVLFhvwU2bFVsOG+BDUcVG8O3wMZQ2emqsT2RfCOXH+ryqOHJfGM8mR15anTR6jqhJARSxJT5" +
            "1pjqOqf2w0g281bTyNA99J0pMLWmwFRBgaU1BZYKCmytKbBVUOBoTYGjgoKh1hQMVVAw0pqCkQoKxlpTMAbIDvVGrtXU5FEcBRL4" +
            "80XydqJAtuJ0CBfKu9A2hvYVfWcKTK0pMFVQYGlNgaWCAltrCmwVFDhaU+CooGCoNQVDFRSMtKZgpIKCsdYUjJXnUHwLBua+KG3Y" +
            "qbmR8z/5bjYliHpzFOrmxTxJIDmmyDROkBvgjOKQXOKu1RWrB06tSXn8+fnl+ub+Nnu6/fz4+20zMyIBulGgMnLBHpyDA6MzB0rj" +
            "qodnIcHsTILKMIXxWTiwOnOgMjjBGpyFBLszCSpjEibnIcHpTILSkGnnLCQMO5MwUkjC8DwzYdSZhLHqxeEMLIw7szDRXzNOuttK" +
            "A+X5/c9gLimwGZVfoTgHD93tRsNUbDyfg4bulqNhqV4sz8FDd+vRsFVPh3Pw0N2ANFRakKPzGE9GdxPSGL4FLdndijSUm5Hn4KG7" +
            "IWmM38J86G5KGhPV6uEcPHS3Js2B8vlwDsdTd3PSNN6A/WAqcEMqvzd1FiK6G5SmeoPyLEx0NylNpWkdxmfiobtJaTrKbYhzENHd" +
            "qDSHyifEWZjoblaaKs1K81w8dDcrTZVm5ehsRHS3K02VdqVpnO3T6G5ZWt0sSy+N5phEWUKWeUXUV4flGc70upuXlgHBhumcg43u" +
            "RqZlQrBhn2VuKDj0tkC+lLPMje7WpmVDsGGdhY3uNqflQLDhnIWN7oanNXw7eqO78WmNINgYnoWN7iaoNQbRouZZ6OhuiFoTtcfE" +
            "ZyChuw1qK/ZuniGSqrvpaRu6B5ja8hbnjymOkyxe+qtMYVi201r2f3y9fX7Jnn+7+9IsdgVza4FV3lYb9CVxpyE2v4mockmJzS4S" +
            "K7yLZvUmsdVFYpVXz/oSWN7+Z48FQTalKHIXWXzlJ+5C4Ug7/EV7v41dSoJgf8/Ympnrm+uPt5//aKZFLJkcO4kfYlpQ66VhuFZH" +
            "zaT4X2vxX+4+3z4dmRgC9HLih+s48d3MRZd8aZxRHC8yl8QKb2xbrQl4+nr3wBb2X55un39tpuCABJLfycJfXVHsLoGIcICJaMQv" +
            "R0P+GWWLNNGUhkb8cjTMCGU9pH4UA/HQwQ46jYhmCSTvaVI0Z7vYeJkyZTtHCdaVkKOCyPFySQIXRYRt76+YDgbiBPprOSiE5HXN" +
            "CNP5OpuivB++Msd+NA/wt7CU3D7cPn36I/v5+olTwtAcuKTZLIYcH34coMjL0iggTCcPVF80aP+13D3fXz98zL4+3D/e/NZMRB1/" +
            "F/mNbygGqBUBRkcCzG8oKq4VAWZHApTXtemdAasjA7b6KdAzA3ZHBhz1WqBnBpyODAwBQgB7pmDYkQL1AU69UzDqSMEYQBP0TMG4" +
            "IwWTby2WpxULk65m0QAoiKdv66izfQgSzeT0bybK24k3j2yn9uX65jeV50oddo6fHu8/5niaZS5DfhUsV8dSIis8WepwmColcnmE" +
            "85s6UiKrzHs46EnmivE/lB5nhadLZl8DXbb3bUdaaIUHTKO+hK6Y+MV9XSmp1aYz7Enssl1feFhOEfuXx8eP35Ly3uFpFroMuay8" +
            "pSRWqLvtniSu6G5Zib8R1S0lckV1j2Vl/kY0t5TMAs0tJbNCxT3sS+aK4jalhXaUTu6epHbq9ucpUl/6q8xPcKhSa9vtz/p/v/uS" +
            "5aI1H9TsA5Y8qNo+qjKKqx9hjfbCqlTVk16ENdsezc5Sus6+jVSxH5+uPz0+ZL98ffrj6EHsDnZ7oY1vwuaSFtroJLT5TZy5Swvd" +
            "bXpb30IEirTM8idGCeGqYIGDVR7W9S1EKP56e//lWBxaDbWc1IjiCG3DD76Fkb5m/V03y1vF20baKekaKrIJVci729PesEJvYcuJ" +
            "XNTjibN4gaiX7cXsfRsbqptfnx4fHp+z51+vnz42M3BIii587EL3VK7hPbOxL0MXLnbxeyrD0XvmYl+GLly8hvAp3KX0TUZJiC5s" +
            "1OL3VB4d9EyKSJYu3JTi+BQ6L/rmpSqHZAg3CUhWVFlQvblvH3v4/Hj/mN3+fvvwcmQjKELfTX7jWzClWstvdJZf4U5p3L/8Zmf5" +
            "rW9ip9iaAKszAfY34R9oTYDdmQDn2yiO05YApzMBQ5WnF/0TMOxMwOibuNbZmoBRZwLGSm879k7AuDMBk2/BidRa/kkX+afpOkP5" +
            "ddRv4WBrj4Ofv/6RXR+6hiIUQpKH/Cputkqpu0Axhrnf2p6Mm6fH+/vsy9ebX6+fb7OPXz8fvOrbIIskIwkK/cJxB3E/yehw1/XI" +
            "raQm5JIO9f0oySxMg8RfBb7KDWMHDfnx68On28eH7OXxt9uH7PPX+5e7L/d3t08HPO3N4sjxsko/fAhwtvKxi78JLj7fPd80y12B" +
            "KyfrRptkW/LcBY4Thf4lw4QSuxG57M3eNEqQH2Vklq1JmizYR/VDyjStUo+SAcXCEfhyXAR4jiMPUUbsFVriDAc45EvO/1/e2TWn" +
            "rWth+P78jF6fC/wFyaUwKngCto9tkuZij4cmNGV22nQC6ZwzZ/rftz8IGDBgS6+ENLnZ3ck0qt4nYr1LX0uGOqXsT9M4JQCDwkQ6" +
            "pmQK7VcQkiyuZD+ZtfSZUmyuIEj7fo9bbsVNk8ANJn2SpOVumgorZqcF13W55dLxmGTRM6LcAa/uNpog1bt9ZtA7CQbe53t1XmRo" +
            "IHfT5ZY1XUgcp3lfUzfLmambZH9mXwV3PvpIgSj15xW0vGpEwjSe9mM39Xwvf3p5ogGE2k6z6h4Qb3yvnfBqr1mVj6k/TEZayd50" +
            "uZ3mYUTC0XrNwA8GlP/Tnnvr+5PukHtWpwkcE9D22fggnYZZW1kD623WDvraOReAdJXNauePp96Jr1XAjcFQ52UJVg4GggP+PSLp" +
            "HEwEBwEVOaSDsBAgbMXSYBYQNgKEo1CRGlYQDgJEF/7kqXwQXQSInkJ1m1hB9JhATLKpZuSRcfp5GlPOFCJv7zCRMiWgOFTBS8IQ" +
            "QMKRTsIAkDAFkLiWTsIEkLAEkDBs6SjYkonwNkwjeushD7ML20Q56DDDUlo5Q6NfkijfkHS9kMZKHDNqsKRW33UGBgMa9e/XDRXl" +
            "ubVBUNvz9qP+ht6L2kfnGPxtCn0eEdEOxYiE4f17ojHwXLoeYkWbbjDWaf2lgRb2FanYo0OakiQhnNdcLrgotaeh5eEL79bzaTok" +
            "7oikQUj9/JrIKE0894byXXZZt7xpifuw1mki54S0PHsxJvc0Sn0yyX6tI+IPqfpbcLV9ZhoNJbQ0JPwlglH3ehe/s29nydPD3/PV" +
            "mTIMR0Rwk4Be674Yir0phsPGwlTjlhMni91JhsPIwlKkshQnjL1pRs9pfhf+lkzHSerTuzQeB8ArkqYorzjS7ZYVEmevj1Xa0GIX" +
            "7Cbxa/a6Sp9mD99nzYZCrQxOEsBQaV4SxV6w7LCwgB7Vur4cC3OvehULCwta/uaCMPaCZaPqTvPfLwqGi7xXLUjUiWgXLPZbUCRW" +
            "cHJgiBT7TSgSKDhBMISJ/SZUiRKcJFhiBJ3QiIwH6R2J4vVBSlHrWXKWsxroafugz2BM43hz3n6dy6GXuoWdlD/X/5Y01nyDMAz8" +
            "fDFIoWpFZzgc73lLP/n5+DxfLtP3mzrvQpQy2VN9PBFRzkqrRNpmOcjJFg01LtwIoWWwVBU+3STQsC3VcO3aeBeBy1KjfK0QXHte" +
            "DxleyDIRvY5iwHYPhlkNB9i+eRbncfvTe86CdbuNlnsrNYcgxF0XOqGr5T3KIK9XNMy3ANYvHqO3tExht0sO+86unQpS78gQT3nl" +
            "D4JpP+t+EpV/5um2BlcNzgpA8cjvqqV3ni9kfMinU5HDfLnUTbws7JSvBSlRmqXx1dK9nrdcuH6e/Uzf6+cq9mZGbd9OLFEeldI6" +
            "661vSo13NSBUmN7bqG9Kkbc3IFjY3uSob0uR9zkgXNje7ahvS5E3PCBcGN/2qG9MlXc+IGQY3/8oitKG60fPB1OXpiOSuCPPH6aJ" +
            "N+GsiFPeVT/IWHrCUtoGatq5dX4YujwsWq6Zlm2/P67ISaa2TcFn1k4LallFyht6kFshZUPyb0PsCWBWbwhSL0++wSPfFCLf7EjU" +
            "b/Lot4ToNzoyAViMAN5vmOkcAKoaeBhoHQaqIngg6B0Mqip4KGgeEqoymDD49D9TLxQUFQw5DCoaeBiIiQqc9+JaMjA4GZg6u0NF" +
            "Aw8DYSFBJgTegGCLcgeZEGxGCOUNGa2DYkUCBwGdQ2JFAgcBnQNiRQIHAa3DYUUDBwKtg2FFAwuC9cHMPomEXZ7uyDhtelYN0/gg" +
            "k5B4w/yI5l3xSFax6xqpse9zen3xnIDKAZwmy9PxTQ7zfTpC3Oy/k/s0356PKLSanZXPrP69+wFz14ciuJdkZw+zx/mP/+Vvhz4/" +
            "p2+/nl6zr08wPCe65Zg61ZyBrvh1BqKlBEQDCxFZR6/bOQ+xpwREEwsRWYTPtBtQ5MiYkRgtLEYbX7H+DEZTCYw2FqMDLxF6lqOj" +
            "BEcHxvHO8wdQj86PQaju0RvRQIZQj77SwKM3qoEQkR59rYNHb1QDIVrgjFsDj97oBmK00WNRfY/e6AZidOAZo/oevRGO4UhJlIyg" +
            "Jt3VYCK9VY2kCK0qb2hg01vZSIxIoy5uxSnv1FvdSI5Qr+5q4dVb4UiQNnxAqm/XW+VIklDDvtLDsLfKQZlPXqgZ6tg9HabVG9VI" +
            "igY6gVR+Yr2RjcRo4h+TU31uvdGN5Ih0bNvUY3a9EY4ECXVsS49F8K1yJEmkY1umJlPsjXIMyXBM/AS+WX2O48UH5FY2EqMh22ts" +
            "NTgaYI6m7JXcKzU4mmCOlvTt1o4aIC0wSKhnd/Xw7K1yJEkHvvCjvmdvlWNITmhCxvDNa+U9eysbiRG+f628Z291IzlCPbvnaODZ" +
            "W91Ijpb07deOGiAtMEgb/sFW37O3ypEkHQHPrKru2VvloD2G8hB+R/Jh3Mvv1Wx1Q0HC97OVt+2KcChJE51HKm/cFeFQktiX2vWY" +
            "b1ekQ1na8o84qxIrbTRLB751o8HO9lY6huVt4A3gO9vK2/dGNRCiIfsuja0ERQNLEWnbjqnDfHsjG0jRkn98qqMERwvL0Yan4+rb" +
            "9UY4kCPUqjU5Nb4RjuE49oYj7I622SQVv/jxqa1uJEekWTtNxmNXDY4GmCP0GFpHD6PZKkeStD7guu5WOZKkDY+R6pvNVjmSpAOP" +
            "kmdJXqlBEufb8YgMgrsPaNwV4VCSH8+6K8KhJD+ieVekQ1l+RPuuSIey/IgGXpEOZfkRLbwiHcPSD3w6phMKPlKux1noPfFwoobs" +
            "jdquQkQNEUTNj3fWak89HOlHtPc9+XCmtvybySoFU1sEU6jdNzuHrlI4xVn+wLv1fGy5U1uPUFpRDkVpSL+14yiC0kCjxJZracLS" +
            "VGVYmmiWlvQTWZYqLC00S6ijN/qM26qwtNEsoU7eaBHEUYUlzsWJ73roWbsmt/Oq0rEwoVfLDD3cp6odSxPq5dd6+E9VO5Ymvljq" +
            "WQdS5pNuwWna0m9IdZUZmzacJtLRrxo5ek+Zsdne0gdlafR+ROmgeEia7+Ee6gb+ABIDv86Wi4f3t8AL+Uep1GloS6EoPqs5hUMN" +
            "bSmUFf0EYehKwlAjovVoKOokCRsOssbDoYq2IMriE6JAdGWRqJHRlkR5pVcQCceWRaJGRusgsX4RTAyKnikLRZ2OtiyK0+eCSBid" +
            "K1koDmUwZREjkrgjzbOIHQ1MWYTmFA41sGURgjDIzSL4RkPhv8KGg9QsggtEab+iQEjOIrhIlPYriITsLIIvSJTuKwiF9CyCi0Vh" +
            "v4JIyM4iuEAUDhzT8TgNI8+l0EOVEnOIHQVMOYQQBkZHZgrBBaF0X61HQo0EtgRCCAWONUuG7IGLQmm7QiiYjtTUgQtD6blCMEjO" +
            "G/giQ+m3YkKDIzdp4AJRuK0QDNdSEwYuCJUp+5eQC0Hx4+/jQPp6Q/Gvc6w26Cd+v/M8iwz6qT/oPc/aAlC+cYFFBSb91bk48td/" +
            "gaUEJv3VGTj093+BFQS2z3913o0k4Fxi4YAJQWW+DQRgXWC5gEl+PAluhJ1cMKStmtTIaEtiTG6J/pu0hypajwgyJhPiD8Tt3ctb" +
            "Yj2mpS2TPhX2GTF7smAciGhLYTCNE/13rA9VsMVMQUvN8sZDjQymmKn9RsyhCo6Yqf1ezDEtLDFTEAz7SmbM5KJQRBtRu1L5HS6J" +
            "QZPvI1JEG723ZGo0MEVMvZfhDyVwhEu9l+KPCWGJlWI+Go7EQMmFoIgwem9IHErgySyBqxHmBTJKptWISiam4Xrkfu+5s0ggg96l" +
            "skcmEtu0C4jAlp4zMmmvpFpA8dfyE0Um9Unk9cVdEbAtadOoOiGMMHQ//FongxGF1sd46jRwDQkN9ywP+9+WwCiIYvrZiwUejpfE" +
            "4oiS1ru4EfEij2p/065WBysM3WNmrQ5WGEKiZlc2Cr7zjzs8gYGze5EBwRQ5g4j4QxonRP9bucekcCDRPWIck8KBRO+4cUwI9xjR" +
            "MHrUa2hJIiLDwM8yOOL5nj/EPhPBMSjWCFavs8XPrC8nMNQI4ENggF8lkM/A4GZgoosSyodgckOw4M9TyKdgcVOw8c+dSKdgs1II" +
            "SZSkQ+KOSNoPvqRx1tiYzzfdMfFTdxpF1HfvdwrK8mL5NXtdpU+zh++z9OvLf8/COSYNwanvDUVAyivFXpZSKQyBKIzoxJtO+D5c" +
            "RWuJ597QpGw/axnxcgOE1VZhO170Nkgn+Sl4j4wPm+O15yqy/F/aIcZeSnz++yX9kX39upg9N0HWQCSUmimQGscyIxjbruebDbGF" +
            "t2EahGHg54Xi4hsvVCcFXC3mr9mP/FgsH05DqdfQfggdtmOCH0O6BAsTxMIC50KXYGGBWNjoh4guAcMGwXDQZV8vAcMBweiiq7Ze" +
            "AkYXBKOHnj5dAkaPCUY/COL8MiN0/nQ6FbG5MpGvLy/LLBdpmoic0IeANQimfaGwupeFtdHXLmMj2aSQVJrhzNXopGJD7NWKs/Zm" +
            "TVDU9b7dYNlvwdRav8mt39Jav8Wt39Zav82t39Fav8Otv6u1/vZpVuwNvfe5/4B443u+nd2itRt6j3i4fLl4WjRaxqjT0DJl+JJE" +
            "2c9Sn3fHbuf3z7EIvVy9vj2s3l7nyxN5wE6nt9KsTgPFbnQf55URvHhMir14kGievfzF8nn28zF9+/n88vD3cd0HXW/0u/4r7+LL" +
            "j5fV4iVr8f+fHufLh9fFr/LLT1kr8+yffsx6k3/150/W2dlTTuHTXRCNB9nomtB0MP82e3teZX+5/KZHwsr3VvPlqvx7X2eZkIf5" +
            "zveK/3tcLGdfn+fp9/nzr+X3xbfNj3kJncSVn8sYLH5keh/Tb7PV4ult/umvP//6BwfwKkU="
    }

    @Test
    fun happyMallParseFixture() {
        val doc = HappyMallSave.parse(fixture(KAS_SAVE_DAT_B64))
        assertNotNull("save.dat asli user harus lolos parse (SHA-256 cocok)", doc)
        doc!!
        assertEquals(3, doc.version)
        assertEquals(0x55bab0c7, doc.xorKey)
        assertEquals(491, doc.fieldA)
        assertEquals(3556, doc.payload.size)
        val sizes = doc.sectionRanges().map { (s, e) -> e - s }
        assertEquals(listOf(224, 540, 72, 2436, 192, 76, 16), sizes)
    }

    @Test
    fun happyMallRebuildWithoutEditsIsByteIdentical() {
        val original = fixture(KAS_SAVE_DAT_B64)
        val doc = HappyMallSave.parse(original)!!
        val sections = doc.sectionRanges().indices.map { doc.sectionBytes(it) }
        assertArrayEquals(original, HappyMallSave.build(doc, sections))
    }

    @Test
    fun happyMallEditedSectionRoundTrips() {
        val doc = HappyMallSave.parse(fixture(KAS_SAVE_DAT_B64))!!
        val sections = doc.sectionRanges().indices
            .map { doc.sectionBytes(it) }.toMutableList()
        val edited = sections[6].copyOf()
        edited[0] = (edited[0].toInt() xor 0xFF).toByte()
        sections[6] = edited
        val reparsed = HappyMallSave.parse(HappyMallSave.build(doc, sections))
        assertNotNull(reparsed)
        reparsed!!
        assertArrayEquals(edited, reparsed.sectionBytes(6))
        for (i in 0 until 6) {
            assertArrayEquals(doc.sectionBytes(i), reparsed.sectionBytes(i))
        }
    }

    @Test
    fun happyMallSaveFileRoundTripByteIdentical() {
        val original = fixture(KAS_SAVE_DAT_B64)
        val doc = HappyMallSave.parse(original)!!
        val file = SaveFile.parseHappyMall("save.dat", doc)
        // 4 entri header (versi, xor_key, sha, field_a) + field
        // bernama dari peta audit (v1.25.0) — bukan lagi 7 entri
        // hex per seksi.
        val fields = HappyMallSave.parseFields(doc)
        assertNotNull("peta field harus cocok persis dengan fixture asli", fields)
        assertEquals(4 + fields!!.size, file.entries.size)
        assertTrue(file.entries.none { it.key.startsWith("hmSection/") })
        assertArrayEquals(original, file.toPlainBytes())
    }

    @Test
    fun happyMallFieldParseFixture() {
        val doc = HappyMallSave.parse(fixture(KAS_SAVE_DAT_B64))!!
        val fields = HappyMallSave.parseFields(doc)
        assertNotNull(fields)
        val byPath = fields!!.associateBy { it.path }
        // Nilai ground-truth dari save asli (audit §9).
        assertEquals(2450L, byPath["PlayerData.coins"]!!.value)
        assertEquals(30L, byPath["PlayerData.diamonds"]!!.value)
        assertEquals("New Player", byPath["PlayerData.name"]!!.value)
        assertEquals(2L, byPath["PlayerData.maxWorker"]!!.value)
        assertEquals(4L, byPath["PlayerData.tutorialStep"]!!.value)
        assertEquals(109L, byPath["PlayerData.playTimeLapsed"]!!.value)
        assertEquals(1L, byPath["ItemManager.itemCount[0]"]!!.value)
        assertEquals(1L, byPath["ItemManager.itemCount[1]"]!!.value)
        assertEquals(50L, byPath["ItemManager.shopItem[2].coinCost"]!!.value)
        assertEquals(0L, byPath["NPCData.entry[0].bonusMaxCoin"]!!.value)
        assertEquals(1L, byPath["RewardsData.countA"]!!.value)
        assertEquals(1L, byPath["RewardsData.countB"]!!.value)
        assertEquals(0L, byPath["InventoryData.itemCount"]!!.value)
        // 5 dari 6 bangunan mengikuti badan CBaseBuildingObject
        // (bangunan[2] tidak — disimpan verbatim, tanpa earnings).
        assertTrue(byPath.containsKey("MapObjectManager.level[0].building[0].base.earnings"))
        assertFalse(byPath.containsKey("MapObjectManager.level[0].building[2].base.earnings"))
        // Field struktural + flag tamper hanya-lihat; ekonomi bisa diedit.
        assertTrue(byPath["PlayerData.coins"]!!.editable)
        assertFalse(byPath["PlayerData.fraudulentFlag"]!!.editable)
        assertFalse(byPath["RewardsData.countA"]!!.editable)
        assertFalse(byPath["MapObjectManager.floorCount"]!!.editable)
    }

    @Test
    fun happyMallFieldEditCoinsDiamondsName() {
        val original = fixture(KAS_SAVE_DAT_B64)
        val doc = HappyMallSave.parse(original)!!
        val file = SaveFile.parseHappyMall("save.dat", doc)
        fun editEntry(key: String, text: String) {
            val e = file.entries.first { it.key == key }
            e.editedText = text
        }
        editEntry("hm/PlayerData.coins", "999999")
        editEntry("hm/PlayerData.diamonds", "777")
        editEntry("hm/PlayerData.name", JSONObject.quote("Mall Baru"))
        val built = file.toPlainBytes()
        val reparsed = HappyMallSave.parse(built)
        assertNotNull("hasil edit harus lolos parse (SHA-256 cocok)", reparsed)
        reparsed!!
        val byPath = HappyMallSave.parseFields(reparsed)!!
            .associateBy { it.path }
        assertEquals(999999L, byPath["PlayerData.coins"]!!.value)
        assertEquals(777L, byPath["PlayerData.diamonds"]!!.value)
        assertEquals("Mall Baru", byPath["PlayerData.name"]!!.value)
        // Byte yang berubah harus tepat di dalam rentang ketiga
        // field itu di payload (coins @4..8, diamonds @8..12,
        // name..0x5c) — tidak ada byte lain yang bergeser.
        val allowed = (4 until 12).toSet() + (0x1C until 0x5C).toSet()
        val oldP = doc.payload
        val newP = reparsed.payload
        assertEquals(oldP.size, newP.size)
        var diff = 0
        for (i in oldP.indices) {
            if (oldP[i] != newP[i]) {
                assertTrue("byte berubah di luar field teredit: @$i", i in allowed)
                diff++
            }
        }
        assertTrue("edit harus mengubah sejumlah byte", diff > 0)
        // Header terpelihara: kunci + field_a sama.
        assertEquals(doc.xorKey, reparsed.xorKey)
        assertEquals(doc.fieldA, reparsed.fieldA)
    }

    @Test
    fun happyMallAcctDetection() {
        assertTrue(HappyMallSave.isAcctFile(ByteArray(296)))
        assertFalse(HappyMallSave.isAcctFile(ByteArray(295)))
    }

    @Test
    fun dmlK4RebuildWithoutEditsIsByteIdentical() {
        val original = fixture(DML_K4_B64)
        val doc = DmlSave.parse(original)
        assertNotNull(doc)
        doc!!
        assertEquals(DmlSave.KIND_K4, doc.kind)
        assertArrayEquals(original, DmlSave.build(doc, doc.jsonText))
    }

    @Test
    fun dmlK3RebuildKeepsJsonContent() {
        val original = fixture(DML_K3_B64)
        val doc = DmlSave.parse(original)
        assertNotNull(doc)
        doc!!
        assertEquals(DmlSave.KIND_K3, doc.kind)
        assertTrue(doc.jsonText.startsWith("{\"_crm_tag\":\"N/A\""))
        assertTrue(doc.jsonText.contains("\"GOLD\":8114"))
        val rebuilt = DmlSave.build(doc, doc.jsonText)
        assertEquals(2, rebuilt[0].toInt())
        assertEquals(5, rebuilt[5].toInt())
        val reparsed = DmlSave.parse(rebuilt)
        assertNotNull(reparsed)
        assertEquals(doc.jsonText, reparsed!!.jsonText)
    }

    @Test
    fun dmlSaveFileEntriesRoundTrip() {
        val doc = DmlSave.parse(fixture(DML_K3_B64))!!
        val file = SaveFile.parseDml("state_k3.bin", doc)
        assertTrue(file.entries.any { it.key == "_crm_tag" })
        val reparsed = DmlSave.parse(file.toPlainBytes())
        assertNotNull(reparsed)
        val file2 = SaveFile.parseDml("state_k3.bin", reparsed!!)
        assertEquals(
            file.entries.map { it.key to it.rawValue },
            file2.entries.map { it.key to it.rawValue },
        )
    }
}
